package com.marcosmoreira.domainmodelstudio.infrastructure.sourcecode.typescript.compilerapi;

import java.time.Duration;

/**
 * Límites duros del proceso Node.js usado por el Compiler API.
 * No descarga herramientas ni altera el proyecto analizado.
 */
public record TypeScriptCompilerApiExecutionPolicy(
        Duration timeout,
        int maxOldSpaceMb,
        int maxFiles,
        long maxRequestBytes,
        long maxStdoutBytes,
        long maxStderrBytes,
        boolean sanitizeEnvironment,
        boolean terminateDescendants
) {
    private static final long MIB = 1024L * 1024L;

    public TypeScriptCompilerApiExecutionPolicy {
        if (timeout == null || timeout.isZero() || timeout.isNegative()) {
            throw new IllegalArgumentException("El timeout del Compiler API debe ser positivo.");
        }
        if (maxOldSpaceMb < 64) {
            throw new IllegalArgumentException("El límite de heap Node debe ser de al menos 64 MiB.");
        }
        if (maxFiles < 1) {
            throw new IllegalArgumentException("El límite de archivos debe ser positivo.");
        }
        if (maxRequestBytes < 1024 || maxStdoutBytes < 1024 || maxStderrBytes < 1024) {
            throw new IllegalArgumentException("Los límites de E/S deben ser de al menos 1024 bytes.");
        }
    }

    public static TypeScriptCompilerApiExecutionPolicy defaults() {
        return new TypeScriptCompilerApiExecutionPolicy(
                Duration.ofSeconds(90),
                768,
                20_000,
                16 * MIB,
                64 * MIB,
                2 * MIB,
                true,
                true
        );
    }

    /** Lee overrides acotados; valores inválidos vuelven al default seguro. */
    public static TypeScriptCompilerApiExecutionPolicy fromSystem() {
        TypeScriptCompilerApiExecutionPolicy defaults = defaults();
        return new TypeScriptCompilerApiExecutionPolicy(
                Duration.ofSeconds(longSetting(
                        "dms.typescript.analysis.timeoutSeconds",
                        "DMS_TYPESCRIPT_ANALYSIS_TIMEOUT_SECONDS",
                        defaults.timeout().toSeconds(), 5, 600)),
                intSetting("dms.typescript.analysis.maxOldSpaceMb",
                        "DMS_TYPESCRIPT_ANALYSIS_MAX_OLD_SPACE_MB",
                        defaults.maxOldSpaceMb(), 64, 8192),
                intSetting("dms.typescript.analysis.maxFiles",
                        "DMS_TYPESCRIPT_ANALYSIS_MAX_FILES",
                        defaults.maxFiles(), 1, 200_000),
                longSetting("dms.typescript.analysis.maxRequestBytes",
                        "DMS_TYPESCRIPT_ANALYSIS_MAX_REQUEST_BYTES",
                        defaults.maxRequestBytes(), 64 * 1024L, 128 * MIB),
                longSetting("dms.typescript.analysis.maxStdoutBytes",
                        "DMS_TYPESCRIPT_ANALYSIS_MAX_STDOUT_BYTES",
                        defaults.maxStdoutBytes(), MIB, 512 * MIB),
                longSetting("dms.typescript.analysis.maxStderrBytes",
                        "DMS_TYPESCRIPT_ANALYSIS_MAX_STDERR_BYTES",
                        defaults.maxStderrBytes(), 64 * 1024L, 32 * MIB),
                booleanSetting("dms.typescript.analysis.sanitizeEnvironment",
                        "DMS_TYPESCRIPT_ANALYSIS_SANITIZE_ENVIRONMENT",
                        defaults.sanitizeEnvironment()),
                booleanSetting("dms.typescript.analysis.terminateDescendants",
                        "DMS_TYPESCRIPT_ANALYSIS_TERMINATE_DESCENDANTS",
                        defaults.terminateDescendants())
        );
    }

    private static int intSetting(String property, String environment, int fallback, int min, int max) {
        return (int) longSetting(property, environment, fallback, min, max);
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
