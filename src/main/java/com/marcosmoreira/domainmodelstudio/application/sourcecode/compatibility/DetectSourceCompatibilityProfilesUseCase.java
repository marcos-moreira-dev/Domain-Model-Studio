package com.marcosmoreira.domainmodelstudio.application.sourcecode.compatibility;

import com.marcosmoreira.domainmodelstudio.application.sourcecode.ParsedCodeConfidence;
import com.marcosmoreira.domainmodelstudio.application.sourcecode.SourceCodeImportRequest;
import com.marcosmoreira.domainmodelstudio.application.sourcecode.SourceLanguageVersion;
import com.marcosmoreira.domainmodelstudio.application.sourcecode.SourceRootDetectionResult;
import com.marcosmoreira.domainmodelstudio.application.sourcecode.SourceRootDetectorPort;

import java.util.ArrayList;
import java.util.LinkedHashSet;
import java.util.List;
import java.util.Set;

/** Orquesta detección de módulos y autodetección de versiones preservando overrides explícitos. */
public final class DetectSourceCompatibilityProfilesUseCase {
    private final SourceRootDetectorPort sourceRootDetector;
    private final SourceCompatibilityProfileDetectorPort profileDetector;

    public DetectSourceCompatibilityProfilesUseCase(
            SourceRootDetectorPort sourceRootDetector,
            SourceCompatibilityProfileDetectorPort profileDetector
    ) {
        if (sourceRootDetector == null) {
            throw new IllegalArgumentException("El detector de raíces fuente no puede ser nulo.");
        }
        if (profileDetector == null) {
            throw new IllegalArgumentException("El detector de perfiles de compatibilidad no puede ser nulo.");
        }
        this.sourceRootDetector = sourceRootDetector;
        this.profileDetector = profileDetector;
    }

    public SourceCompatibilityDetectionResult detect(SourceCodeImportRequest request) {
        if (request == null) {
            throw new IllegalArgumentException("La solicitud de importación no puede ser nula.");
        }

        SourceRootDetectionResult rootDetection = sourceRootDetector.detect(request);
        SourceCompatibilityDetectionResult detected = profileDetector.detect(new SourceCompatibilityDetectionRequest(
                request.projectRoot(),
                rootDetection.sourceRoots(),
                CompatibilityProfileMode.AUTO
        ));

        List<SourceCompatibilityProfile> preferred = applyPreferredLanguageOverrides(
                detected.profiles(), request.preferredLanguageVersions());
        OverrideApplication explicit = applyExplicitOverrides(preferred, request.compatibilityOverrides());

        List<String> warnings = new ArrayList<>(rootDetection.warnings());
        warnings.addAll(detected.warnings());
        warnings.addAll(explicit.warnings());
        return new SourceCompatibilityDetectionResult(request.projectRoot(), explicit.profiles(), warnings);
    }

    private static List<SourceCompatibilityProfile> applyPreferredLanguageOverrides(
            List<SourceCompatibilityProfile> profiles,
            List<SourceLanguageVersion> preferredVersions
    ) {
        if (preferredVersions == null || preferredVersions.isEmpty()) {
            return profiles;
        }
        List<SourceCompatibilityProfile> updated = new ArrayList<>(profiles.size());
        for (SourceCompatibilityProfile profile : profiles) {
            SourceLanguageVersion preferred = preferredVersions.stream()
                    .filter(version -> version.language() == profile.sourceLanguage())
                    .filter(version -> !version.versionHint().isBlank())
                    .findFirst()
                    .orElse(null);
            if (preferred == null) {
                updated.add(profile);
                continue;
            }

            List<VersionedTechnologySelection> selections = profile.selections().stream()
                    .map(selection -> selection.technology().kind() == CompatibilityTechnologyKind.LANGUAGE
                            ? overrideSelection(selection, preferred.versionHint(), preferred.language().id() + ".preferredVersion")
                            : selection)
                    .toList();
            updated.add(new SourceCompatibilityProfile(
                    profile.id(),
                    profile.moduleId(),
                    profile.sourceRootId(),
                    CompatibilityProfileMode.AUTO_WITH_OVERRIDES,
                    selections
            ));
        }
        return List.copyOf(updated);
    }

    private static OverrideApplication applyExplicitOverrides(
            List<SourceCompatibilityProfile> profiles,
            List<SourceCompatibilityOverride> overrides
    ) {
        if (overrides == null || overrides.isEmpty()) {
            return new OverrideApplication(profiles, List.of());
        }

        Set<String> appliedKeys = new LinkedHashSet<>();
        List<SourceCompatibilityProfile> updatedProfiles = new ArrayList<>(profiles.size());
        for (SourceCompatibilityProfile profile : profiles) {
            List<VersionedTechnologySelection> selections = profile.selections().stream()
                    .map(selection -> explicitOverride(profile, selection, overrides, appliedKeys))
                    .toList();
            boolean overridden = selections.stream().anyMatch(VersionedTechnologySelection::hasOverride);
            CompatibilityProfileMode mode = overridden
                    ? CompatibilityProfileMode.AUTO_WITH_OVERRIDES
                    : profile.mode();
            updatedProfiles.add(new SourceCompatibilityProfile(
                    profile.id(),
                    profile.moduleId(),
                    profile.sourceRootId(),
                    mode,
                    selections
            ));
        }

        List<String> warnings = overrides.stream()
                .filter(override -> !appliedKeys.contains(override.key()))
                .map(override -> "Override no aplicado: la tecnología " + override.technologyId()
                        + " no existe en el source root " + override.sourceRootId() + ".")
                .toList();
        return new OverrideApplication(List.copyOf(updatedProfiles), warnings);
    }

    private static VersionedTechnologySelection explicitOverride(
            SourceCompatibilityProfile profile,
            VersionedTechnologySelection selection,
            List<SourceCompatibilityOverride> overrides,
            Set<String> appliedKeys
    ) {
        SourceCompatibilityOverride override = overrides.stream()
                .filter(candidate -> candidate.sourceRootId().equals(profile.sourceRootId()))
                .filter(candidate -> candidate.technologyId().equals(selection.technology().id()))
                .findFirst()
                .orElse(null);
        if (override == null) {
            return selection;
        }
        appliedKeys.add(override.key());
        return overrideSelection(selection, override.requestedVersion(),
                profile.sourceRootId() + "." + selection.technology().id());
    }

    private static VersionedTechnologySelection overrideSelection(
            VersionedTechnologySelection selection,
            String version,
            String evidenceKey
    ) {
        return new VersionedTechnologySelection(
                selection.technology(),
                version,
                selection.detectedVersion(),
                selection.detectionConfidence(),
                appendOverrideEvidence(selection.evidence(), evidenceKey, version)
        );
    }

    private static List<CompatibilityEvidence> appendOverrideEvidence(
            List<CompatibilityEvidence> evidence,
            String key,
            String version
    ) {
        List<CompatibilityEvidence> updated = new ArrayList<>(evidence == null ? List.of() : evidence);
        updated.add(CompatibilityEvidence.file(
                CompatibilityEvidenceKind.USER_OVERRIDE,
                "",
                key,
                version,
                ParsedCodeConfidence.HIGH
        ));
        return List.copyOf(updated);
    }

    private record OverrideApplication(
            List<SourceCompatibilityProfile> profiles,
            List<String> warnings
    ) {
        private OverrideApplication {
            profiles = List.copyOf(profiles == null ? List.of() : profiles);
            warnings = List.copyOf(warnings == null ? List.of() : warnings);
        }
    }
}
