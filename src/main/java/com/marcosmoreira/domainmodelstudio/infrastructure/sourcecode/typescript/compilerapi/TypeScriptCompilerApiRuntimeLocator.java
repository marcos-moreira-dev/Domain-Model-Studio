package com.marcosmoreira.domainmodelstudio.infrastructure.sourcecode.typescript.compilerapi;

import java.nio.file.Path;
import java.util.Optional;

/** Descubre Node.js y un módulo TypeScript resoluble para una raíz concreta. */
@FunctionalInterface
public interface TypeScriptCompilerApiRuntimeLocator {
    Optional<TypeScriptCompilerApiRuntime> locate(Path sourceRootPath);
}
