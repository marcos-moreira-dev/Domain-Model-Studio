package com.marcosmoreira.domainmodelstudio.application.sourcecode.compatibility;

/** Override explícito y acotado a un source root; nunca vuelve global una versión detectada. */
public record SourceCompatibilityOverride(
        String sourceRootId,
        String technologyId,
        String requestedVersion
) {
    public SourceCompatibilityOverride {
        sourceRootId = required(sourceRootId, "sourceRootId");
        technologyId = required(technologyId, "technologyId");
        requestedVersion = required(requestedVersion, "requestedVersion");
    }

    public String key() {
        return sourceRootId + "::" + technologyId;
    }

    private static String required(String value, String label) {
        String normalized = value == null ? "" : value.strip();
        if (normalized.isBlank()) {
            throw new IllegalArgumentException("El " + label + " del override no puede estar vacío.");
        }
        return normalized;
    }
}
