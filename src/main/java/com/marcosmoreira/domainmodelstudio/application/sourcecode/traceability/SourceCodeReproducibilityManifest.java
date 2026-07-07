package com.marcosmoreira.domainmodelstudio.application.sourcecode.traceability;

import java.util.List;

/**
 * Manifiesto determinista de una corrida del motor código → modelo neutral.
 *
 * <p>No contiene reloj, PID, ruta absoluta del checkout ni memoria usada: esos datos son útiles
 * para diagnóstico operativo, pero romperían la reproducibilidad. Las huellas son SHA-256 en
 * hexadecimal y el {@code runFingerprint} enlaza entrada, configuración, ejecución y salida.</p>
 */
public record SourceCodeReproducibilityManifest(
        String schemaVersion,
        String algorithmRevision,
        String inputFingerprint,
        String configurationFingerprint,
        String executionFingerprint,
        String outputFingerprint,
        String runFingerprint,
        int sourceRootCount,
        int sourceFileCount,
        List<String> traceLines
) {
    public SourceCodeReproducibilityManifest {
        schemaVersion = required(schemaVersion, "schemaVersion");
        algorithmRevision = required(algorithmRevision, "algorithmRevision");
        inputFingerprint = normalize(inputFingerprint);
        configurationFingerprint = normalize(configurationFingerprint);
        executionFingerprint = normalize(executionFingerprint);
        outputFingerprint = normalize(outputFingerprint);
        runFingerprint = normalize(runFingerprint);
        sourceRootCount = Math.max(0, sourceRootCount);
        sourceFileCount = Math.max(0, sourceFileCount);
        traceLines = List.copyOf(traceLines == null ? List.of() : traceLines.stream()
                .filter(value -> value != null && !value.isBlank())
                .map(String::strip)
                .toList());
    }

    public static SourceCodeReproducibilityManifest unavailable() {
        return new SourceCodeReproducibilityManifest(
                "1", "unavailable", "", "", "", "", "", 0, 0, List.of());
    }

    public boolean available() {
        return !runFingerprint.isBlank();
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
