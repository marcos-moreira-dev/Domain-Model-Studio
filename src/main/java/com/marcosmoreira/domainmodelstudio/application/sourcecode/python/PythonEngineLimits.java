package com.marcosmoreira.domainmodelstudio.application.sourcecode.python;

/** Límites que viajan dentro de la solicitud versionada al worker. */
public record PythonEngineLimits(
        int maxFiles,
        long maxTotalSourceBytes,
        long maxResultBytes
) {
    public PythonEngineLimits {
        if (maxFiles < 1 || maxTotalSourceBytes < 1 || maxResultBytes < 1) {
            throw new IllegalArgumentException("Los límites del motor Python deben ser positivos.");
        }
    }

    public static PythonEngineLimits defaults() {
        return new PythonEngineLimits(20_000, 64L * 1024 * 1024, 64L * 1024 * 1024);
    }
}
