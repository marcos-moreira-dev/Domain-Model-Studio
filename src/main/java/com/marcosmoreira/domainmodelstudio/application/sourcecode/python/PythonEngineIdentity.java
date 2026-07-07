package com.marcosmoreira.domainmodelstudio.application.sourcecode.python;

/** Identidad auditable del worker Python que respondió al protocolo. */
public record PythonEngineIdentity(
        String engineId,
        String engineVersion,
        String runtimeVersion,
        String protocolVersion,
        int schemaVersion
) {
    public PythonEngineIdentity {
        engineId = required(engineId, "engineId");
        engineVersion = normalize(engineVersion);
        runtimeVersion = normalize(runtimeVersion);
        protocolVersion = required(protocolVersion, "protocolVersion");
        if (schemaVersion < 1) {
            throw new IllegalArgumentException("schemaVersion debe ser positivo.");
        }
    }

    public boolean protocolCompatible() {
        return schemaVersion == PythonEngineProtocol.SCHEMA_VERSION
                && PythonEngineProtocol.PROTOCOL_VERSION.equals(protocolVersion);
    }

    private static String required(String value, String label) {
        String normalized = normalize(value);
        if (normalized.isBlank()) {
            throw new IllegalArgumentException(label + " no puede estar vacío.");
        }
        return normalized;
    }

    private static String normalize(String value) {
        return value == null ? "" : value.strip();
    }
}
