package com.marcosmoreira.domainmodelstudio.infrastructure.sourcecode.compatibility;

import com.marcosmoreira.domainmodelstudio.application.sourcecode.ParsedCodeConfidence;
import com.marcosmoreira.domainmodelstudio.application.sourcecode.SourceLanguage;
import com.marcosmoreira.domainmodelstudio.application.sourcecode.SourceRoot;
import com.marcosmoreira.domainmodelstudio.application.sourcecode.compatibility.*;
import java.util.*;

    final class CompatibilityDetectionAccumulator {
        private final SourceRoot root;
        private final List<String> warnings;
        private final Map<String, Candidate> candidates = new LinkedHashMap<>();

        CompatibilityDetectionAccumulator(SourceRoot root, List<String> warnings) {
            this.root = root;
            this.warnings = warnings;
        }

        void ensureLanguage(SourceLanguage language) {
            CompatibilityTechnology technology = switch (language) {
                case JAVA -> SourceCompatibilityTechnologies.JAVA;
                case TYPESCRIPT -> SourceCompatibilityTechnologies.TYPESCRIPT;
                case PYTHON -> SourceCompatibilityTechnologies.PYTHON;
                case UNKNOWN -> null;
            };
            if (technology != null) {
                candidates.putIfAbsent(technology.id(), new Candidate(technology, "", ParsedCodeConfidence.UNKNOWN,
                        new ArrayList<>(), false));
            }
        }

        void add(
                CompatibilityTechnology technology,
                String version,
                ParsedCodeConfidence confidence,
                CompatibilityEvidence evidence
        ) {
            if (technology == null) {
                return;
            }
            String normalizedVersion = version == null ? "" : version.strip();
            ParsedCodeConfidence normalizedConfidence = confidence == null ? ParsedCodeConfidence.UNKNOWN : confidence;
            Candidate existing = candidates.get(technology.id());
            boolean existingOnlyInherited = existing != null
                    && !existing.evidence().isEmpty()
                    && existing.evidence().stream().allMatch(item -> item.kind() == CompatibilityEvidenceKind.INHERITED_DESCRIPTOR);
            if (existing == null) {
                List<CompatibilityEvidence> evidenceList = new ArrayList<>();
                if (evidence != null) {
                    evidenceList.add(evidence);
                }
                candidates.put(technology.id(), new Candidate(
                        technology, normalizedVersion, normalizedConfidence, evidenceList, false));
                return;
            }

            if (evidence != null) {
                existing.evidence().add(evidence);
            }
            if (normalizedVersion.isBlank()) {
                if (existing.version().isBlank() && normalizedConfidence.score() > existing.confidence().score()) {
                    candidates.put(technology.id(), existing.withConfidence(normalizedConfidence));
                }
                return;
            }
            if (existing.version().isBlank()) {
                candidates.put(technology.id(), existing.withVersion(normalizedVersion, normalizedConfidence, false));
                return;
            }
            if (sameVersion(existing.version(), normalizedVersion)) {
                if (normalizedConfidence.score() > existing.confidence().score()) {
                    candidates.put(technology.id(), existing.withVersion(existing.version(), normalizedConfidence, false));
                }
                return;
            }

            boolean existingExact = CompatibilityVersion.parse(existing.version()).isPresent();
            boolean incomingExact = CompatibilityVersion.parse(normalizedVersion).isPresent();
            if (existingExact != incomingExact) {
                if (incomingExact && normalizedConfidence.score() >= existing.confidence().score()) {
                    candidates.put(technology.id(), existing.withVersion(normalizedVersion, normalizedConfidence, false));
                    return;
                }
                if (existingExact && existing.confidence().score() >= normalizedConfidence.score()) {
                    return;
                }
            }

            if (normalizedConfidence.score() > existing.confidence().score()) {
                boolean expectedLocalOverride = existingOnlyInherited
                        && evidence != null
                        && evidence.kind() == CompatibilityEvidenceKind.BUILD_DESCRIPTOR;
                if (!expectedLocalOverride) {
                    warnConflict(technology, existing.version(), normalizedVersion, "se priorizó la evidencia de mayor confianza");
                }
                candidates.put(technology.id(), existing.withVersion(normalizedVersion, normalizedConfidence, false));
                return;
            }
            if (normalizedConfidence.score() < existing.confidence().score()) {
                warnConflict(technology, existing.version(), normalizedVersion, "se conservó la evidencia de mayor confianza");
                return;
            }

            if (existingExact != incomingExact) {
                String selected = incomingExact ? normalizedVersion : existing.version();
                ParsedCodeConfidence selectedConfidence = incomingExact ? normalizedConfidence : existing.confidence();
                warnConflict(technology, existing.version(), normalizedVersion,
                        "se priorizó la versión numérica concreta ante evidencia de igual autoridad");
                candidates.put(technology.id(), existing.withVersion(selected, selectedConfidence, false));
                return;
            }

            warnConflict(technology, existing.version(), normalizedVersion,
                    "no se afirmó una versión por conflicto de igual confianza");
            candidates.put(technology.id(), existing.withVersion("", ParsedCodeConfidence.LOW, true));
        }

        Optional<Candidate> selection(CompatibilityTechnology technology) {
            return Optional.ofNullable(candidates.get(technology.id()));
        }

        void warn(String warning) {
            if (warning != null && !warning.isBlank()) {
                warnings.add(warning);
            }
        }

        SourceCompatibilityProfile toProfile(CompatibilityProfileMode mode) {
            List<VersionedTechnologySelection> selections = candidates.values().stream()
                    .sorted(Comparator.comparingInt(candidate -> candidate.technology().kind().ordinal()))
                    .map(candidate -> new VersionedTechnologySelection(
                            candidate.technology(),
                            "",
                            candidate.version(),
                            candidate.confidence(),
                            List.copyOf(candidate.evidence())
                    ))
                    .toList();
            return new SourceCompatibilityProfile(
                    root.id() + "-compatibility",
                    root.id(),
                    root.id(),
                    mode == null ? CompatibilityProfileMode.AUTO : mode,
                    selections
            );
        }

        private void warnConflict(CompatibilityTechnology technology, String left, String right, String resolution) {
            warnings.add("Conflicto de autodetección en " + root.displayName() + " para "
                    + technology.displayName() + ": '" + left + "' vs '" + right + "'; " + resolution + ".");
        }

        private static boolean sameVersion(String left, String right) {
            Optional<CompatibilityVersion> parsedLeft = CompatibilityVersion.parse(left);
            Optional<CompatibilityVersion> parsedRight = CompatibilityVersion.parse(right);
            if (parsedLeft.isPresent() && parsedRight.isPresent()) {
                return parsedLeft.get().equals(parsedRight.get());
            }
            return left.equals(right);
        }

    private record Candidate(
            CompatibilityTechnology technology,
            String version,
            ParsedCodeConfidence confidence,
            List<CompatibilityEvidence> evidence,
            boolean conflicted
    ) {
        Candidate withVersion(String newVersion, ParsedCodeConfidence newConfidence, boolean newConflicted) {
            return new Candidate(technology, newVersion, newConfidence, evidence, newConflicted);
        }

        Candidate withConfidence(ParsedCodeConfidence newConfidence) {
            return new Candidate(technology, version, newConfidence, evidence, conflicted);
        }
    }
}
