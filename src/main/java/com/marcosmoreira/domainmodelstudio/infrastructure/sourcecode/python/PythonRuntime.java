package com.marcosmoreira.domainmodelstudio.infrastructure.sourcecode.python;

import java.util.List;

/** Runtime Python ejecutado sin shell y siempre con flags de aislamiento. */
public record PythonRuntime(
        List<String> commandPrefix,
        String runtimeVersion,
        PythonRuntimeOrigin origin,
        PythonRuntimeTrust trust
) {
    public PythonRuntime {
        commandPrefix = List.copyOf(commandPrefix == null ? List.of() : commandPrefix.stream()
                .filter(value -> value != null && !value.isBlank())
                .map(String::strip)
                .toList());
        if (commandPrefix.isEmpty()) {
            throw new IllegalArgumentException("El comando del runtime Python no puede estar vacío.");
        }
        runtimeVersion = runtimeVersion == null ? "" : runtimeVersion.strip();
        origin = origin == null ? PythonRuntimeOrigin.SYSTEM_DISCOVERY : origin;
        trust = trust == null ? PythonRuntimeTrust.SYSTEM_DISCOVERED : trust;
    }
}
