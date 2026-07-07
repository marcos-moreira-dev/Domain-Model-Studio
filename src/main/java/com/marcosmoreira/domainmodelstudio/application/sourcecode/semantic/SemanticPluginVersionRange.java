package com.marcosmoreira.domainmodelstudio.application.sourcecode.semantic;

/** Rango tecnológico declarado por un plugin; no se confunde con compatibilidad global de versiones. */
public record SemanticPluginVersionRange(
        String minimumInclusive,
        String maximumExclusive,
        SemanticPluginVersionRangeMode mode,
        String note
) {
    public SemanticPluginVersionRange {
        minimumInclusive = normalize(minimumInclusive);
        maximumExclusive = normalize(maximumExclusive);
        mode = mode == null ? SemanticPluginVersionRangeMode.UNBOUNDED_UNVERIFIED : mode;
        note = normalize(note);
        if (mode == SemanticPluginVersionRangeMode.ENFORCED
                && minimumInclusive.isBlank() && maximumExclusive.isBlank()) {
            throw new IllegalArgumentException("Un rango ENFORCED debe declarar al menos un límite.");
        }
    }

    public static SemanticPluginVersionRange unboundedUnverified(String note) {
        return new SemanticPluginVersionRange("", "", SemanticPluginVersionRangeMode.UNBOUNDED_UNVERIFIED, note);
    }

    private static String normalize(String value) {
        return value == null ? "" : value.strip();
    }
}
