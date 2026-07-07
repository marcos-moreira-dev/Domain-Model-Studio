package com.marcosmoreira.domainmodelstudio.application.export;

/** Viewport calculado para exportaciones visuales rasterizadas. */
public record VisualExportViewport(double minX, double minY, double width, double height) {

    public int pixelWidth() {
        return Math.max(1, (int) Math.ceil(width));
    }

    public int pixelHeight() {
        return Math.max(1, (int) Math.ceil(height));
    }
}
