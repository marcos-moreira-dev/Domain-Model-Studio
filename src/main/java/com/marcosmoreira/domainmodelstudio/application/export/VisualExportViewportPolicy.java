package com.marcosmoreira.domainmodelstudio.application.export;

import java.io.IOException;
import java.util.Locale;

/**
 * Calcula viewport documental para exportaciones PNG y evita snapshots imposibles de manejar.
 */
public final class VisualExportViewportPolicy {

    public static final double DEFAULT_EXPORT_PADDING = 48.0;
    public static final long DEFAULT_MAX_RAW_SNAPSHOT_BYTES = 900L * 1024L * 1024L;

    private final double padding;
    private final long maxRawSnapshotBytes;

    public VisualExportViewportPolicy() {
        this(DEFAULT_EXPORT_PADDING, DEFAULT_MAX_RAW_SNAPSHOT_BYTES);
    }

    public VisualExportViewportPolicy(double padding, long maxRawSnapshotBytes) {
        if (padding < 0) {
            throw new IllegalArgumentException("El margen de exportación no puede ser negativo.");
        }
        if (maxRawSnapshotBytes <= 0) {
            throw new IllegalArgumentException("El límite de memoria bruta debe ser positivo.");
        }
        this.padding = padding;
        this.maxRawSnapshotBytes = maxRawSnapshotBytes;
    }

    public VisualExportViewport viewportFor(double minX, double minY, double contentWidth, double contentHeight) {
        double width = Math.max(1.0, contentWidth + padding * 2.0);
        double height = Math.max(1.0, contentHeight + padding * 2.0);
        return new VisualExportViewport(minX - padding, minY - padding, width, height);
    }

    public void assertReasonableSnapshotSize(int width, int height) throws IOException {
        long rawBytes = Math.multiplyExact(Math.max(1, width), Math.max(1, height)) * 4L;
        if (rawBytes > maxRawSnapshotBytes) {
            throw new IOException("La imagen PNG sería demasiado grande para exportar de forma segura: "
                    + width + " x " + height + " px; RAM bruta aproximada sin compresión: "
                    + formatMib(rawBytes) + ". Reduce el contenido exportado o usa SVG.");
        }
    }

    public String formatMib(long bytes) {
        return String.format(Locale.ROOT, "%.1f MiB", bytes / 1024.0 / 1024.0);
    }
}
