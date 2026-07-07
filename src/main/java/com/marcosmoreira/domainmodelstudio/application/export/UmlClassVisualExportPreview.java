package com.marcosmoreira.domainmodelstudio.application.export;

import java.util.Locale;

/** Resumen previo de una proyección UML ya congelada, antes de elegir archivo destino. */
public record UmlClassVisualExportPreview(
        String scopeLabel,
        int pixelWidth,
        int pixelHeight,
        int materializedClassCount,
        int moduleCount,
        int visibleConnectorCount,
        int summarizedSourceRelationCount,
        long estimatedRawBytes,
        String readabilityNotice
) {
    public UmlClassVisualExportPreview {
        scopeLabel = scopeLabel == null || scopeLabel.isBlank() ? "Vista actual" : scopeLabel.strip();
        pixelWidth = Math.max(1, pixelWidth);
        pixelHeight = Math.max(1, pixelHeight);
        materializedClassCount = Math.max(0, materializedClassCount);
        moduleCount = Math.max(0, moduleCount);
        visibleConnectorCount = Math.max(0, visibleConnectorCount);
        summarizedSourceRelationCount = Math.max(0, summarizedSourceRelationCount);
        estimatedRawBytes = Math.max(0L, estimatedRawBytes);
        readabilityNotice = readabilityNotice == null ? "" : readabilityNotice.strip();
    }

    public String dimensionsLabel() {
        return pixelWidth + " × " + pixelHeight + " px";
    }

    public String estimatedMemoryLabel() {
        return String.format(Locale.ROOT, "%.1f MiB", estimatedRawBytes / 1024.0 / 1024.0);
    }
}
