package com.marcosmoreira.domainmodelstudio.application.sourcecode;

import java.util.LinkedHashMap;
import java.util.List;
import java.util.Map;

/** Anotación Java o decorador TypeScript/Python conservado con argumentos auditables. */
public record ParsedCodeAnnotation(
        String name,
        Map<String, String> arguments,
        String rawText,
        ParsedCodeSourceSpan sourceSpan
) {
    public ParsedCodeAnnotation {
        name = normalizeOrDefault(name, rawText);
        arguments = Map.copyOf(arguments == null ? Map.of() : new LinkedHashMap<>(arguments));
        rawText = normalize(rawText);
        sourceSpan = sourceSpan == null ? ParsedCodeSourceSpan.none() : sourceSpan;
    }

    public static ParsedCodeAnnotation of(String rawText) {
        String raw = normalize(rawText);
        String name = raw;
        if (name.startsWith("@")) {
            name = name.substring(1);
        }
        int parenthesis = name.indexOf('(');
        if (parenthesis >= 0) {
            name = name.substring(0, parenthesis);
        }
        return new ParsedCodeAnnotation(name, Map.of(), raw, ParsedCodeSourceSpan.none());
    }

    public static List<ParsedCodeAnnotation> fromRawNames(List<String> rawNames) {
        return (rawNames == null ? List.<String>of() : rawNames).stream()
                .map(ParsedCodeAnnotation::of)
                .toList();
    }

    public boolean matches(String expectedName) {
        String expected = normalize(expectedName);
        if (expected.isBlank()) {
            return false;
        }
        return name.equals(expected) || name.endsWith("." + expected) || rawText.contains(expected);
    }

    private static String normalizeOrDefault(String value, String fallback) {
        String normalized = normalize(value);
        if (normalized.startsWith("@")) {
            normalized = normalized.substring(1);
        }
        if (!normalized.isBlank()) {
            return normalized;
        }
        String fallbackValue = normalize(fallback);
        if (fallbackValue.startsWith("@")) {
            fallbackValue = fallbackValue.substring(1);
        }
        int parenthesis = fallbackValue.indexOf('(');
        return parenthesis >= 0 ? fallbackValue.substring(0, parenthesis) : fallbackValue;
    }

    private static String normalize(String value) {
        return value == null ? "" : value.strip();
    }
}
