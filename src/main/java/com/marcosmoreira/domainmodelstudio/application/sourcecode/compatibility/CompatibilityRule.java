package com.marcosmoreira.domainmodelstudio.application.sourcecode.compatibility;

/** Restricción declarativa: una versión del sujeto admite un rango de otra tecnología. */
public record CompatibilityRule(
        String id,
        CompatibilityTechnology subjectTechnology,
        CompatibilityVersionRange subjectVersions,
        CompatibilityTechnology requiredTechnology,
        CompatibilityVersionRange supportedVersions,
        String rationale,
        String reference
) {
    public CompatibilityRule {
        id = required(id, "id");
        if (subjectTechnology == null || requiredTechnology == null) {
            throw new IllegalArgumentException("Las tecnologías de una regla no pueden ser nulas.");
        }
        if (subjectVersions == null || supportedVersions == null) {
            throw new IllegalArgumentException("Los rangos de una regla no pueden ser nulos.");
        }
        rationale = normalize(rationale);
        reference = normalize(reference);
    }

    private static String required(String value, String label) {
        String normalized = normalize(value);
        if (normalized.isBlank()) {
            throw new IllegalArgumentException("El " + label + " de la regla no puede estar vacío.");
        }
        return normalized;
    }

    private static String normalize(String value) {
        return value == null ? "" : value.strip();
    }
}
