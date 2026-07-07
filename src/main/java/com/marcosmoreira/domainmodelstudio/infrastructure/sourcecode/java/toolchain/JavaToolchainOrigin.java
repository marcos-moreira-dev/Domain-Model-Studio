package com.marcosmoreira.domainmodelstudio.infrastructure.sourcecode.java.toolchain;

/** Procedencia auditable de un JDK candidato para analizar código Java. */
public enum JavaToolchainOrigin {
    CURRENT_RUNTIME,
    EXPLICIT_CONFIGURATION,
    MAVEN_TOOLCHAINS,
    GRADLE_CONFIGURATION,
    ENVIRONMENT,
    PATH,
    UNKNOWN
}
