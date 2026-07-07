package com.marcosmoreira.domainmodelstudio.application.sourcecode.compatibility;

import com.marcosmoreira.domainmodelstudio.application.sourcecode.SourceLanguage;

/** Identidad extensible de una tecnología cuya versión puede afectar la interpretación del código. */
public record CompatibilityTechnology(
        String id,
        String displayName,
        CompatibilityTechnologyKind kind,
        SourceLanguage language
) {
    public CompatibilityTechnology {
        id = required(id, "id");
        displayName = normalizeOrDefault(displayName, id);
        kind = kind == null ? CompatibilityTechnologyKind.LIBRARY : kind;
        language = language == null ? SourceLanguage.UNKNOWN : language;
    }

    private static String required(String value, String label) {
        String normalized = normalize(value);
        if (normalized.isBlank()) {
            throw new IllegalArgumentException("El " + label + " de la tecnología no puede estar vacío.");
        }
        return normalized;
    }

    private static String normalizeOrDefault(String value, String fallback) {
        String normalized = normalize(value);
        return normalized.isBlank() ? fallback : normalized;
    }

    private static String normalize(String value) {
        return value == null ? "" : value.strip();
    }
}
