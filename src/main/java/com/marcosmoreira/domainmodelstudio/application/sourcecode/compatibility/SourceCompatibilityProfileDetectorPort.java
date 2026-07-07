package com.marcosmoreira.domainmodelstudio.application.sourcecode.compatibility;

/** Puerto para autodetectar versiones sin acoplar la aplicación a Maven, Gradle, npm, Poetry u otros formatos. */
@FunctionalInterface
public interface SourceCompatibilityProfileDetectorPort {
    SourceCompatibilityDetectionResult detect(SourceCompatibilityDetectionRequest request);
}
