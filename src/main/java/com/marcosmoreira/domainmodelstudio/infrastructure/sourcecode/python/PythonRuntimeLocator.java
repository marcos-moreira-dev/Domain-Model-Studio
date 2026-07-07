package com.marcosmoreira.domainmodelstudio.infrastructure.sourcecode.python;

import java.util.Optional;

public interface PythonRuntimeLocator {
    Optional<PythonRuntime> locate();
}
