package com.marcosmoreira.domainmodelstudio.application.sourcecode.capability;

/**
 * Nivel de fidelidad que un backend de parsing puede prometer para una versión solicitada.
 *
 * <p>No equivale a compatibilidad binaria del proyecto ni a compatibilidad del framework: describe
 * exclusivamente la capacidad del backend de análisis de código fuente usado por DMS.
 */
public enum SourceCodeParserCapabilityLevel {
    FULL(4),
    PARTIAL(3),
    UNKNOWN(2),
    UNSUPPORTED(1);

    private final int priority;

    SourceCodeParserCapabilityLevel(int priority) {
        this.priority = priority;
    }

    public int priority() {
        return priority;
    }
}
