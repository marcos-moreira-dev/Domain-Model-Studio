package com.marcosmoreira.domainmodelstudio.infrastructure.sourcecode.typescript.compilerapi;

import java.time.Duration;

/** Política de descubrimiento y sondeo del runtime externo TypeScript. */
public record TypeScriptCompilerApiRuntimePolicy(
        Duration probeTimeout,
        long maxProbeOutputBytes,
        boolean allowProjectLocalCompiler,
        boolean sanitizeEnvironment,
        boolean terminateDescendants
) {
    public TypeScriptCompilerApiRuntimePolicy {
        if (probeTimeout == null || probeTimeout.isZero() || probeTimeout.isNegative()) {
            throw new IllegalArgumentException("El timeout de sondeo debe ser positivo.");
        }
        if (maxProbeOutputBytes < 1024) {
            throw new IllegalArgumentException("El límite de salida del sondeo debe ser de al menos 1024 bytes.");
        }
    }

    public static TypeScriptCompilerApiRuntimePolicy defaults() {
        return new TypeScriptCompilerApiRuntimePolicy(
                Duration.ofSeconds(5),
                64 * 1024L,
                false,
                true,
                true
        );
    }

    public static TypeScriptCompilerApiRuntimePolicy fromSystem() {
        TypeScriptCompilerApiRuntimePolicy defaults = defaults();
        return new TypeScriptCompilerApiRuntimePolicy(
                Duration.ofSeconds(longSetting(
                        "dms.typescript.runtime.probeTimeoutSeconds",
                        "DMS_TYPESCRIPT_RUNTIME_PROBE_TIMEOUT_SECONDS",
                        defaults.probeTimeout().toSeconds(), 1, 30)),
                longSetting("dms.typescript.runtime.maxProbeOutputBytes",
                        "DMS_TYPESCRIPT_RUNTIME_MAX_PROBE_OUTPUT_BYTES",
                        defaults.maxProbeOutputBytes(), 1024, 1024 * 1024L),
                booleanSetting("dms.typescript.allowProjectLocalCompiler",
                        "DMS_TYPESCRIPT_ALLOW_PROJECT_LOCAL_COMPILER",
                        defaults.allowProjectLocalCompiler()),
                booleanSetting("dms.typescript.runtime.sanitizeEnvironment",
                        "DMS_TYPESCRIPT_RUNTIME_SANITIZE_ENVIRONMENT",
                        defaults.sanitizeEnvironment()),
                booleanSetting("dms.typescript.runtime.terminateDescendants",
                        "DMS_TYPESCRIPT_RUNTIME_TERMINATE_DESCENDANTS",
                        defaults.terminateDescendants())
        );
    }

    private static long longSetting(String property, String environment, long fallback, long min, long max) {
        String raw = firstNonBlank(System.getProperty(property), System.getenv(environment));
        if (raw.isBlank()) return fallback;
        try {
            long value = Long.parseLong(raw);
            return Math.max(min, Math.min(max, value));
        } catch (NumberFormatException exception) {
            return fallback;
        }
    }

    private static boolean booleanSetting(String property, String environment, boolean fallback) {
        String raw = firstNonBlank(System.getProperty(property), System.getenv(environment));
        if (raw.isBlank()) return fallback;
        if (raw.equalsIgnoreCase("true")) return true;
        if (raw.equalsIgnoreCase("false")) return false;
        return fallback;
    }

    private static String firstNonBlank(String... values) {
        for (String value : values == null ? new String[0] : values) {
            if (value != null && !value.isBlank()) return value.strip();
        }
        return "";
    }
}
