package com.marcosmoreira.domainmodelstudio.application.sourcecode;

/** Import, export o alias de módulo detectado por un parser de código fuente. */
public record ParsedCodeImport(
        String rawName,
        String qualifiedName,
        String alias,
        boolean wildcard,
        boolean staticImport,
        ParsedCodeSourceSpan sourceSpan
) {
    public ParsedCodeImport {
        rawName = normalize(rawName);
        qualifiedName = normalizeOrDefault(qualifiedName, rawName);
        alias = normalize(alias);
        sourceSpan = sourceSpan == null ? ParsedCodeSourceSpan.none() : sourceSpan;
    }

    public static ParsedCodeImport simple(String qualifiedName) {
        return new ParsedCodeImport(qualifiedName, qualifiedName, "", false, false, ParsedCodeSourceSpan.none());
    }

    public String effectiveName() {
        return alias.isBlank() ? qualifiedName : alias;
    }

    private static String normalizeOrDefault(String value, String fallback) {
        String normalized = normalize(value);
        return normalized.isBlank() ? normalize(fallback) : normalized;
    }

    private static String normalize(String value) {
        return value == null ? "" : value.strip();
    }
}
