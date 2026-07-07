package com.marcosmoreira.domainmodelstudio.infrastructure.sourcecode.python;

import java.time.Duration;

/** Límites duros para el worker Python local; no instala ni ejecuta dependencias del proyecto. */
public record PythonEngineExecutionPolicy(
        Duration timeout,
        Duration probeTimeout,
        int maxFiles,
        long maxTotalSourceBytes,
        long maxRequestBytes,
        long maxStdoutBytes,
        long maxStderrBytes,
        boolean sanitizeEnvironment,
        boolean terminateDescendants
) {
    private static final long MIB = 1024L * 1024L;

    public PythonEngineExecutionPolicy {
        if (timeout == null || timeout.isZero() || timeout.isNegative()) {
            throw new IllegalArgumentException("El timeout Python debe ser positivo.");
        }
        if (probeTimeout == null || probeTimeout.isZero() || probeTimeout.isNegative()) {
            throw new IllegalArgumentException("El timeout de probe Python debe ser positivo.");
        }
        if (maxFiles < 1 || maxTotalSourceBytes < 1 || maxRequestBytes < 1024
                || maxStdoutBytes < 1024 || maxStderrBytes < 1024) {
            throw new IllegalArgumentException("Los límites del worker Python no son válidos.");
        }
    }

    public static PythonEngineExecutionPolicy defaults() {
        return new PythonEngineExecutionPolicy(
                Duration.ofSeconds(60),
                Duration.ofSeconds(4),
                20_000,
                64 * MIB,
                16 * MIB,
                64 * MIB,
                2 * MIB,
                true,
                true);
    }
}
