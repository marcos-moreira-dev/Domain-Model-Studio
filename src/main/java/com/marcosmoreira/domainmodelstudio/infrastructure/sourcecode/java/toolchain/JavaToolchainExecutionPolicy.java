package com.marcosmoreira.domainmodelstudio.infrastructure.sourcecode.java.toolchain;

import java.time.Duration;

/** Límites del worker javac externo para evitar bloqueos y salidas ilimitadas. */
public record JavaToolchainExecutionPolicy(
        Duration timeout,
        long maxStdoutBytes,
        long maxStderrBytes
) {
    public JavaToolchainExecutionPolicy {
        timeout = timeout == null || timeout.isZero() || timeout.isNegative()
                ? Duration.ofSeconds(90) : timeout;
        maxStdoutBytes = maxStdoutBytes <= 0 ? 256 * 1024 : maxStdoutBytes;
        maxStderrBytes = maxStderrBytes <= 0 ? 512 * 1024 : maxStderrBytes;
    }

    public static JavaToolchainExecutionPolicy defaults() {
        return new JavaToolchainExecutionPolicy(Duration.ofSeconds(90), 256 * 1024, 512 * 1024);
    }
}
