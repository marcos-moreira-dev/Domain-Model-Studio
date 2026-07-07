package com.marcosmoreira.domainmodelstudio.infrastructure.sourcecode.typescript.compilerapi;

/**
 * Límites conservadores para invalidación incremental transitiva basada en {@code .tsbuildinfo}.
 *
 * <p>La política usa firmas de declaración y {@code referencedMap} únicamente cuando el build info
 * ya fue aceptado por la política incremental. Si la evidencia no es concluyente, el backend conserva
 * el comportamiento de freshness previo y no inventa una clausura de dependencias.</p>
 */
public record TypeScriptTransitiveInvalidationSettings(
        boolean enabled,
        int maxAffectedFiles,
        int maxAffectedPathMetadata
) {
    private static final int MIN_AFFECTED_FILES = 1;
    private static final int MAX_AFFECTED_FILES = 1_000_000;
    private static final int MIN_PATH_METADATA = 0;
    private static final int MAX_PATH_METADATA = 2_000;

    public TypeScriptTransitiveInvalidationSettings {
        if (maxAffectedFiles < MIN_AFFECTED_FILES || maxAffectedFiles > MAX_AFFECTED_FILES) {
            throw new IllegalArgumentException("maxAffectedFiles debe estar entre 1 y 1000000.");
        }
        if (maxAffectedPathMetadata < MIN_PATH_METADATA || maxAffectedPathMetadata > MAX_PATH_METADATA) {
            throw new IllegalArgumentException("maxAffectedPathMetadata debe estar entre 0 y 2000.");
        }
    }

    public static TypeScriptTransitiveInvalidationSettings defaults() {
        return new TypeScriptTransitiveInvalidationSettings(true, 50_000, 100);
    }

    /** Lee overrides seguros; cualquier valor inválido conserva el default. */
    public static TypeScriptTransitiveInvalidationSettings fromSystem() {
        TypeScriptTransitiveInvalidationSettings defaults = defaults();
        boolean enabled = booleanSetting(
                "dms.typescript.transitiveInvalidation.enabled",
                "DMS_TYPESCRIPT_TRANSITIVE_INVALIDATION_ENABLED",
                defaults.enabled());
        int maxAffectedFiles = intSetting(
                "dms.typescript.transitiveInvalidation.maxAffectedFiles",
                "DMS_TYPESCRIPT_TRANSITIVE_INVALIDATION_MAX_AFFECTED_FILES",
                defaults.maxAffectedFiles(),
                MIN_AFFECTED_FILES,
                MAX_AFFECTED_FILES);
        int maxAffectedPathMetadata = intSetting(
                "dms.typescript.transitiveInvalidation.maxAffectedPathMetadata",
                "DMS_TYPESCRIPT_TRANSITIVE_INVALIDATION_MAX_AFFECTED_PATH_METADATA",
                defaults.maxAffectedPathMetadata(),
                MIN_PATH_METADATA,
                MAX_PATH_METADATA);
        return new TypeScriptTransitiveInvalidationSettings(enabled, maxAffectedFiles, maxAffectedPathMetadata);
    }

    private static boolean booleanSetting(String property, String environment, boolean fallback) {
        String raw = firstNonBlank(System.getProperty(property), System.getenv(environment));
        if (raw.isBlank()) return fallback;
        return switch (raw.strip().toLowerCase(java.util.Locale.ROOT)) {
            case "true", "1", "yes", "on" -> true;
            case "false", "0", "no", "off" -> false;
            default -> fallback;
        };
    }

    private static int intSetting(
            String property,
            String environment,
            int fallback,
            int min,
            int max
    ) {
        String raw = firstNonBlank(System.getProperty(property), System.getenv(environment));
        if (raw.isBlank()) return fallback;
        try {
            int value = Integer.parseInt(raw.strip());
            return value < min || value > max ? fallback : value;
        } catch (NumberFormatException ignored) {
            return fallback;
        }
    }

    private static String firstNonBlank(String... values) {
        for (String value : values == null ? new String[0] : values) {
            if (value != null && !value.isBlank()) return value.strip();
        }
        return "";
    }
}
