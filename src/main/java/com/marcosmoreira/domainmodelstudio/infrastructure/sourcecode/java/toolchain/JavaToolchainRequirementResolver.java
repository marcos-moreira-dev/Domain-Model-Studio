package com.marcosmoreira.domainmodelstudio.infrastructure.sourcecode.java.toolchain;

import com.marcosmoreira.domainmodelstudio.application.sourcecode.SourceRoot;

/** Interpreta Maven/Gradle sin ejecutar código de build ni wrappers del repositorio. */
public interface JavaToolchainRequirementResolver {
    JavaToolchainRequirementResolution resolve(SourceRoot sourceRoot);
}
