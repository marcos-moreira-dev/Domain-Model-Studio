package com.marcosmoreira.domainmodelstudio.application.sourcecode;

import java.util.List;

/** Referencia neutral a un tipo, con soporte para genéricos/arrays/opcionales sin resolver todavía. */
public record ParsedCodeTypeRef(
        String rawText,
        String simpleName,
        String qualifiedName,
        List<ParsedCodeTypeRef> typeArguments,
        boolean arrayLike,
        boolean collectionLike,
        boolean optionalLike
) {
    private static final ParsedCodeTypeRef UNKNOWN = new ParsedCodeTypeRef("", "", "", List.of(), false, false, false);

    public ParsedCodeTypeRef {
        rawText = normalize(rawText);
        qualifiedName = normalize(qualifiedName);
        simpleName = normalizeOrDefault(simpleName, inferSimpleName(qualifiedName.isBlank() ? rawText : qualifiedName));
        typeArguments = List.copyOf(typeArguments == null ? List.of() : typeArguments);
    }

    public static ParsedCodeTypeRef unknown() {
        return UNKNOWN;
    }

    public static ParsedCodeTypeRef fromRaw(String rawText) {
        String raw = normalize(rawText);
        if (raw.isBlank()) {
            return unknown();
        }
        boolean array = raw.endsWith("[]") || raw.startsWith("Array<");
        boolean collection = containsAny(raw, "List<", "Set<", "Collection<", "Iterable<", "Array<", "[]", "list[", "set[");
        boolean optional = containsAny(raw, "Optional<", "Optional[", " | null", " | undefined", "Union[") || raw.endsWith("?");
        String base = stripDecorations(raw);
        return new ParsedCodeTypeRef(raw, inferSimpleName(base), base, List.of(), array, collection, optional);
    }

    public boolean isKnown() {
        return !rawText.isBlank() || !simpleName.isBlank() || !qualifiedName.isBlank();
    }

    public String displayName() {
        if (!rawText.isBlank()) {
            return rawText;
        }
        if (!qualifiedName.isBlank()) {
            return qualifiedName;
        }
        return simpleName;
    }

    private static boolean containsAny(String value, String... candidates) {
        for (String candidate : candidates) {
            if (value.contains(candidate)) {
                return true;
            }
        }
        return false;
    }

    private static String stripDecorations(String value) {
        String out = value.strip();
        while (out.endsWith("[]") || out.endsWith("?")) {
            out = out.substring(0, out.length() - (out.endsWith("[]") ? 2 : 1)).strip();
        }
        int generic = out.indexOf('<');
        int bracket = out.indexOf('[');
        int union = out.indexOf('|');
        int cut = positiveMin(generic, bracket, union);
        if (cut >= 0) {
            out = out.substring(0, cut).strip();
        }
        return out;
    }

    private static int positiveMin(int... values) {
        int min = -1;
        for (int value : values) {
            if (value >= 0 && (min < 0 || value < min)) {
                min = value;
            }
        }
        return min;
    }

    private static String inferSimpleName(String value) {
        String normalized = normalize(value);
        if (normalized.isBlank()) {
            return "";
        }
        int dot = normalized.lastIndexOf('.');
        return dot >= 0 ? normalized.substring(dot + 1) : normalized;
    }

    private static String normalizeOrDefault(String value, String fallback) {
        String normalized = normalize(value);
        return normalized.isBlank() ? normalize(fallback) : normalized;
    }

    private static String normalize(String value) {
        return value == null ? "" : value.strip();
    }
}
