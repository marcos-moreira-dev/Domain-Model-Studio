package com.marcosmoreira.domainmodelstudio.application.export;

/**
 * Plan inmutable para rasterizar un lienzo sin exceder el presupuesto de memoria.
 *
 * <p>En modo {@link RasterExportMode#TILED_STREAMING} {@code tileHeight} expresa
 * la altura máxima de cada franja rasterizada. El PNG final conserva una sola
 * imagen; las franjas son únicamente una estrategia interna de memoria.</p>
 */
public record RasterExportPlan(
        int pixelWidth,
        int pixelHeight,
        double requestedScale,
        double effectiveScale,
        long rawBytes,
        RasterExportMode mode,
        int tileHeight,
        boolean scaleAdjusted
) {

    public RasterExportPlan {
        if (pixelWidth <= 0 || pixelHeight <= 0) {
            throw new IllegalArgumentException("Las dimensiones raster deben ser positivas.");
        }
        if (!Double.isFinite(requestedScale) || requestedScale <= 0.0
                || !Double.isFinite(effectiveScale) || effectiveScale <= 0.0) {
            throw new IllegalArgumentException("Las escalas raster deben ser positivas y finitas.");
        }
        if (rawBytes <= 0L) {
            throw new IllegalArgumentException("El tamaño raster bruto debe ser positivo.");
        }
        if (mode == null) {
            throw new IllegalArgumentException("El modo raster es obligatorio.");
        }
        if (tileHeight <= 0 || tileHeight > pixelHeight) {
            throw new IllegalArgumentException("La altura de tile debe pertenecer al raster.");
        }
    }

    public int tileCount() {
        return (pixelHeight + tileHeight - 1) / tileHeight;
    }

    public long peakTileRawBytes() {
        return Math.min(rawBytes, (long) pixelWidth * tileHeight * 4L);
    }
}
