package com.marcosmoreira.domainmodelstudio.infrastructure.sourcecode.java.toolchain;

/** Origen declarativo de una restricción de toolchain Java del proyecto analizado. */
public enum JavaToolchainRequirementOrigin {
    MAVEN_STANDARD_TOOLCHAIN,
    MAVEN_SELECT_JDK_TOOLCHAIN,
    GRADLE_JAVA_TOOLCHAIN,
    UNKNOWN
}
