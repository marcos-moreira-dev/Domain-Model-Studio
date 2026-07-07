package com.marcosmoreira.domainmodelstudio.infrastructure.sourcecode.java.toolchain;

import java.time.Duration;

/** Límites conservadores para descubrir/probar toolchains Java locales. */
public record JavaToolchainDiscoverySettings(
        Duration probeTimeout,
        int maxCandidates
) {
    public JavaToolchainDiscoverySettings {
        probeTimeout = probeTimeout == null || probeTimeout.isNegative() || probeTimeout.isZero()
                ? Duration.ofSeconds(5) : probeTimeout;
        maxCandidates = maxCandidates <= 0 ? 64 : Math.min(maxCandidates, 256);
    }

    public static JavaToolchainDiscoverySettings defaults() {
        return new JavaToolchainDiscoverySettings(Duration.ofSeconds(5), 64);
    }
}
