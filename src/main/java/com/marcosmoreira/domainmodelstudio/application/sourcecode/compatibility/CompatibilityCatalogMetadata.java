package com.marcosmoreira.domainmodelstudio.application.sourcecode.compatibility;

import java.time.LocalDate;

/** Revisión explícita para saber con qué fotografía de compatibilidad se evaluó un proyecto. */
public record CompatibilityCatalogMetadata(
        String id,
        String revision,
        LocalDate verifiedOn,
        String description
) {
    public CompatibilityCatalogMetadata {
        id = normalizeOrDefault(id, "unspecified");
        revision = normalizeOrDefault(revision, "unspecified");
        description = normalize(description);
    }

    public static CompatibilityCatalogMetadata unspecified() {
        return new CompatibilityCatalogMetadata("unspecified", "unspecified", null, "");
    }

    private static String normalizeOrDefault(String value, String fallback) {
        String normalized = normalize(value);
        return normalized.isBlank() ? fallback : normalized;
    }

    private static String normalize(String value) {
        return value == null ? "" : value.strip();
    }
}
