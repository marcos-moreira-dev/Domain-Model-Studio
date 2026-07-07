package com.marcosmoreira.domainmodelstudio.infrastructure.sourcecode.typescript.compilerapi;

/**
 * Política conservadora para usar evidencia de {@code .tsbuildinfo} al decidir coherencia source/output.
 *
 * <p>El build info es evidencia complementaria: si no es utilizable, el backend vuelve a timestamps
 * sin inventar frescura. Por defecto se exige que la versión del build info coincida con el Compiler API
 * que lo interpreta.</p>
 */
public record TypeScriptIncrementalBuildGraphSettings(
        boolean enabled,
        long maxBuildInfoBytes,
        boolean requireCompilerVersionMatch
) {
    private static final long MIN_BUILD_INFO_BYTES = 1_024;
    private static final long MAX_BUILD_INFO_BYTES = 64L * 1024 * 1024;

    public TypeScriptIncrementalBuildGraphSettings {
        if (maxBuildInfoBytes < MIN_BUILD_INFO_BYTES || maxBuildInfoBytes > MAX_BUILD_INFO_BYTES) {
            throw new IllegalArgumentException("El límite .tsbuildinfo debe estar entre 1024 y 67108864 bytes.");
        }
    }

    public static TypeScriptIncrementalBuildGraphSettings defaults() {
        return new TypeScriptIncrementalBuildGraphSettings(true, 16L * 1024 * 1024, true);
    }

    /** Lee overrides seguros; cualquier valor inválido conserva el default. */
    public static TypeScriptIncrementalBuildGraphSettings fromSystem() {
        TypeScriptIncrementalBuildGraphSettings defaults = defaults();
        boolean enabled = booleanSetting(
                "dms.typescript.buildGraph.enabled",
                "DMS_TYPESCRIPT_BUILD_GRAPH_ENABLED",
                defaults.enabled());
        boolean requireVersionMatch = booleanSetting(
                "dms.typescript.buildGraph.requireCompilerVersionMatch",
                "DMS_TYPESCRIPT_BUILD_GRAPH_REQUIRE_COMPILER_VERSION_MATCH",
                defaults.requireCompilerVersionMatch());
        long maxBytes = longSetting(
                "dms.typescript.buildGraph.maxBuildInfoBytes",
                "DMS_TYPESCRIPT_BUILD_GRAPH_MAX_BUILD_INFO_BYTES",
                defaults.maxBuildInfoBytes(),
                MIN_BUILD_INFO_BYTES,
                MAX_BUILD_INFO_BYTES);
        return new TypeScriptIncrementalBuildGraphSettings(enabled, maxBytes, requireVersionMatch);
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

    private static long longSetting(
            String property,
            String environment,
            long fallback,
            long min,
            long max
    ) {
        String raw = firstNonBlank(System.getProperty(property), System.getenv(environment));
        if (raw.isBlank()) return fallback;
        try {
            long value = Long.parseLong(raw.strip());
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
