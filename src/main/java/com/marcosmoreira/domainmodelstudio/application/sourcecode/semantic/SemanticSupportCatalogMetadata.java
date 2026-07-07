package com.marcosmoreira.domainmodelstudio.application.sourcecode.semantic;

import java.time.LocalDate;

/** Identidad auditable del catálogo de soporte semántico. */
public record SemanticSupportCatalogMetadata(
        String id,
        int schemaVersion,
        String revision,
        LocalDate verifiedOn,
        String description
) {
    public SemanticSupportCatalogMetadata {
        id = required(id, "id");
        if (schemaVersion < 1) throw new IllegalArgumentException("schemaVersion debe ser >= 1.");
        revision = required(revision, "revision");
        description = normalize(description);
    }
    private static String required(String value, String label) {
        String normalized = normalize(value);
        if (normalized.isBlank()) throw new IllegalArgumentException(label + " no puede estar vacío.");
        return normalized;
    }
    private static String normalize(String value) { return value == null ? "" : value.strip(); }
}
