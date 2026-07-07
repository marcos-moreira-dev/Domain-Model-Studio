package com.marcosmoreira.domainmodelstudio.application.sourcecode.compatibility;

import java.util.ArrayList;
import java.util.List;
import java.util.Optional;

/** Catálogo declarativo; no mezcla reglas de compatibilidad con parsers ni con la GUI. */
public final class CompatibilityCatalog {
    private final CompatibilityCatalogMetadata metadata;
    private final List<CompatibilityRule> rules;

    public CompatibilityCatalog(List<CompatibilityRule> rules) {
        this(CompatibilityCatalogMetadata.unspecified(), rules);
    }

    public CompatibilityCatalog(CompatibilityCatalogMetadata metadata, List<CompatibilityRule> rules) {
        this.metadata = metadata == null ? CompatibilityCatalogMetadata.unspecified() : metadata;
        this.rules = List.copyOf(rules == null ? List.of() : rules);
    }

    public CompatibilityCatalogMetadata metadata() {
        return metadata;
    }

    public List<CompatibilityRule> rules() {
        return rules;
    }

    public List<CompatibilityRule> rulesForSubject(String technologyId) {
        String normalized = normalize(technologyId);
        return rules.stream()
                .filter(rule -> rule.subjectTechnology().id().equals(normalized))
                .toList();
    }

    public CompatibilityAssessment evaluate(SourceCompatibilityProfile profile) {
        if (profile == null) {
            return new CompatibilityAssessment(CompatibilityStatus.NOT_EVALUATED, List.of());
        }

        List<CompatibilityFinding> findings = new ArrayList<>();
        for (VersionedTechnologySelection subject : profile.selections()) {
            List<CompatibilityRule> subjectRules = rulesForSubject(subject.technology().id());
            if (subjectRules.isEmpty()) {
                continue;
            }

            Optional<String> subjectVersion = subject.effectiveVersion(profile.mode());
            if (subjectVersion.isEmpty()) {
                findings.add(unknownCoverage(subject, "No hay versión efectiva para evaluar la tecnología."));
                continue;
            }
            if (CompatibilityVersion.parse(subjectVersion.get()).isEmpty()) {
                findings.add(unknownCoverage(subject, "La versión efectiva no es numéricamente comparable: " + subjectVersion.get()));
                continue;
            }

            List<CompatibilityRule> applicable = subjectRules.stream()
                    .filter(rule -> rule.subjectVersions().matches(subjectVersion.get()))
                    .toList();
            if (applicable.isEmpty()) {
                findings.add(unknownCoverage(subject,
                        "El catálogo no contiene una regla para " + subject.technology().displayName() + " " + subjectVersion.get() + "."));
                continue;
            }

            for (CompatibilityRule rule : applicable) {
                findings.add(evaluateRule(profile, subjectVersion.get(), rule));
            }
        }

        return new CompatibilityAssessment(aggregate(findings), findings);
    }

    private CompatibilityFinding evaluateRule(
            SourceCompatibilityProfile profile,
            String subjectVersion,
            CompatibilityRule rule
    ) {
        Optional<VersionedTechnologySelection> requiredSelection = profile.selection(rule.requiredTechnology().id());
        if (requiredSelection.isEmpty()) {
            return finding(CompatibilityStatus.UNKNOWN, rule,
                    "Falta " + rule.requiredTechnology().displayName() + " en el perfil para validar "
                            + rule.subjectTechnology().displayName() + " " + subjectVersion + ".");
        }

        Optional<String> requiredVersion = requiredSelection.get().effectiveVersion(profile.mode());
        if (requiredVersion.isEmpty()) {
            return finding(CompatibilityStatus.UNKNOWN, rule,
                    "No hay versión efectiva de " + rule.requiredTechnology().displayName() + " para validar la regla.");
        }
        if (CompatibilityVersion.parse(requiredVersion.get()).isEmpty()) {
            return finding(CompatibilityStatus.UNKNOWN, rule,
                    "La versión de " + rule.requiredTechnology().displayName() + " no es numéricamente comparable: "
                            + requiredVersion.get());
        }

        boolean compatible = rule.supportedVersions().matches(requiredVersion.get());
        String message = rule.subjectTechnology().displayName() + " " + subjectVersion
                + (compatible ? " es compatible con " : " no es compatible con ")
                + rule.requiredTechnology().displayName() + " " + requiredVersion.get()
                + "; rango esperado: " + rule.supportedVersions().displayExpression() + ".";
        return finding(compatible ? CompatibilityStatus.COMPATIBLE : CompatibilityStatus.INCOMPATIBLE, rule, message);
    }

    private static CompatibilityFinding unknownCoverage(VersionedTechnologySelection subject, String message) {
        return new CompatibilityFinding(
                CompatibilityStatus.UNKNOWN,
                "",
                subject.technology().id(),
                "",
                message,
                ""
        );
    }

    private static CompatibilityFinding finding(CompatibilityStatus status, CompatibilityRule rule, String message) {
        return new CompatibilityFinding(
                status,
                rule.id(),
                rule.subjectTechnology().id(),
                rule.requiredTechnology().id(),
                message,
                rule.reference()
        );
    }

    private static CompatibilityStatus aggregate(List<CompatibilityFinding> findings) {
        if (findings.isEmpty()) {
            return CompatibilityStatus.NOT_EVALUATED;
        }
        if (findings.stream().anyMatch(finding -> finding.status() == CompatibilityStatus.INCOMPATIBLE)) {
            return CompatibilityStatus.INCOMPATIBLE;
        }
        if (findings.stream().anyMatch(finding -> finding.status() == CompatibilityStatus.UNKNOWN)) {
            return CompatibilityStatus.UNKNOWN;
        }
        return CompatibilityStatus.COMPATIBLE;
    }

    private static String normalize(String value) {
        return value == null ? "" : value.strip();
    }
}
