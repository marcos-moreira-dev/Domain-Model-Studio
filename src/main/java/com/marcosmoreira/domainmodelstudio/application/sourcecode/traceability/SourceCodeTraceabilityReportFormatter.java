package com.marcosmoreira.domainmodelstudio.application.sourcecode.traceability;

/** Formato textual estable y copiable para auditoría de una corrida del motor. */
public final class SourceCodeTraceabilityReportFormatter {
    public String format(SourceCodeReproducibilityManifest manifest) {
        if (manifest == null || !manifest.available()) {
            return "Source analysis reproducibility: unavailable\n";
        }
        StringBuilder out = new StringBuilder();
        out.append("schema=").append(manifest.schemaVersion()).append('\n');
        out.append("algorithm=").append(manifest.algorithmRevision()).append('\n');
        out.append("roots=").append(manifest.sourceRootCount()).append('\n');
        out.append("files=").append(manifest.sourceFileCount()).append('\n');
        out.append("input=").append(manifest.inputFingerprint()).append('\n');
        out.append("configuration=").append(manifest.configurationFingerprint()).append('\n');
        out.append("execution=").append(manifest.executionFingerprint()).append('\n');
        out.append("output=").append(manifest.outputFingerprint()).append('\n');
        out.append("run=").append(manifest.runFingerprint()).append('\n');
        out.append("trace:\n");
        manifest.traceLines().forEach(line -> out.append("  ").append(line).append('\n'));
        return out.toString();
    }
}
