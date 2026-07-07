package com.marcosmoreira.domainmodelstudio.application.sourcecode.semantic;

/** Identidad versionada del registro de plugins semánticos ejecutables. */
public record SemanticPluginRegistryMetadata(
        int schemaVersion,
        String id,
        String revision,
        String verifiedOn
) {
    public SemanticPluginRegistryMetadata {
        if (schemaVersion <= 0) throw new IllegalArgumentException("schemaVersion debe ser positivo.");
        id = required(id, "id");
        revision = required(revision, "revision");
        verifiedOn = required(verifiedOn, "verifiedOn");
    }

    private static String required(String value, String label) {
        String normalized = value == null ? "" : value.strip();
        if (normalized.isBlank()) throw new IllegalArgumentException(label + " no puede estar vacío.");
        return normalized;
    }
}
