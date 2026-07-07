package com.marcosmoreira.domainmodelstudio.application.sourcecode.compatibility;

/** Hallazgo auditable producido al evaluar una regla o una cobertura faltante. */
public record CompatibilityFinding(
        CompatibilityStatus status,
        String ruleId,
        String subjectTechnologyId,
        String requiredTechnologyId,
        String message,
        String reference
) {
    public CompatibilityFinding {
        status = status == null ? CompatibilityStatus.UNKNOWN : status;
        ruleId = normalize(ruleId);
        subjectTechnologyId = normalize(subjectTechnologyId);
        requiredTechnologyId = normalize(requiredTechnologyId);
        message = normalize(message);
        reference = normalize(reference);
    }

    private static String normalize(String value) {
        return value == null ? "" : value.strip();
    }
}
