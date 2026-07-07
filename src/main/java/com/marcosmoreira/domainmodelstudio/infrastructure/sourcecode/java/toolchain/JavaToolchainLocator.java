package com.marcosmoreira.domainmodelstudio.infrastructure.sourcecode.java.toolchain;

import com.marcosmoreira.domainmodelstudio.application.sourcecode.SourceRoot;
import java.util.List;

/** Descubre JDK locales sin ejecutar código del proyecto analizado. */
public interface JavaToolchainLocator {
    List<JavaToolchain> discover(SourceRoot sourceRoot);
}
