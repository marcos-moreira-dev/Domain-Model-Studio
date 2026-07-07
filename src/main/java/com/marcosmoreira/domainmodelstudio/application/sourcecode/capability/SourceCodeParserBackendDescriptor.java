package com.marcosmoreira.domainmodelstudio.application.sourcecode.capability;

import com.marcosmoreira.domainmodelstudio.application.sourcecode.SourceLanguage;

/** Identidad auditable del backend concreto que interpreta un lenguaje. */
public record SourceCodeParserBackendDescriptor(
        String id,
        String displayName,
        String backendVersion,
        String runtimeVersion,
        SourceLanguage language
) {
    public SourceCodeParserBackendDescriptor {
        id = required(id, "id");
        displayName = normalizeOrDefault(displayName, id);
        backendVersion = normalize(backendVersion);
        runtimeVersion = normalize(runtimeVersion);
        language = language == null ? SourceLanguage.UNKNOWN : language;
    }

    public static SourceCodeParserBackendDescriptor legacy(Class<?> implementationClass) {
        Class<?> type = implementationClass == null ? SourceCodeParserBackendDescriptor.class : implementationClass;
        return new SourceCodeParserBackendDescriptor(
                "legacy:" + type.getName(),
                type.getSimpleName(),
                "legacy",
                System.getProperty("java.version", ""),
                SourceLanguage.UNKNOWN
        );
    }

    private static String required(String value, String label) {
        String normalized = normalize(value);
        if (normalized.isBlank()) {
            throw new IllegalArgumentException("El " + label + " del backend no puede estar vacío.");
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
