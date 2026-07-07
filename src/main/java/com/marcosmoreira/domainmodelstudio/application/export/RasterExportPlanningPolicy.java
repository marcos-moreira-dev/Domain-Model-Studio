package com.marcosmoreira.domainmodelstudio.application.export;

import java.io.IOException;

/**
 * Decide escala y estrategia de memoria para exportaciones raster.
 *
 * <p>Los lienzos pequeños conservan el optimizador adaptativo de imagen completa.
 * Los grandes se rasterizan por franjas y se escriben progresivamente. Cuando el
 * número solicitado de píxeles supera el límite operativo, la escala se reduce de
 * forma proporcional antes de materializar ningún bitmap.</p>
 */
public final class RasterExportPlanningPolicy {

    public static final long DEFAULT_SINGLE_IMAGE_RAW_BYTES = 64L * 1024L * 1024L;
    public static final long DEFAULT_TILE_RAW_BYTES = 32L * 1024L * 1024L;
    public static final long DEFAULT_MAX_OUTPUT_PIXELS = 360_000_000L;
    public static final int DEFAULT_MAX_PIXEL_DIMENSION = 100_000;
    public static final double DEFAULT_MIN_EFFECTIVE_SCALE = 0.25;

    private static final double MIN_LOGICAL_SIZE = 1.0;

    private final long singleImageRawBytes;
    private final long tileRawBytes;
    private final long maxOutputPixels;
    private final int maxPixelDimension;
    private final double minEffectiveScale;

    public RasterExportPlanningPolicy() {
        this(DEFAULT_SINGLE_IMAGE_RAW_BYTES, DEFAULT_TILE_RAW_BYTES,
                DEFAULT_MAX_OUTPUT_PIXELS, DEFAULT_MAX_PIXEL_DIMENSION,
                DEFAULT_MIN_EFFECTIVE_SCALE);
    }

    public RasterExportPlanningPolicy(
            long singleImageRawBytes,
            long tileRawBytes,
            long maxOutputPixels,
            int maxPixelDimension,
            double minEffectiveScale
    ) {
        if (singleImageRawBytes <= 0L || tileRawBytes <= 0L || maxOutputPixels <= 0L
                || maxPixelDimension <= 0 || !Double.isFinite(minEffectiveScale)
                || minEffectiveScale <= 0.0) {
            throw new IllegalArgumentException("El presupuesto raster debe ser positivo.");
        }
        this.singleImageRawBytes = singleImageRawBytes;
        this.tileRawBytes = tileRawBytes;
        this.maxOutputPixels = maxOutputPixels;
        this.maxPixelDimension = maxPixelDimension;
        this.minEffectiveScale = minEffectiveScale;
    }

    public RasterExportPlan plan(double logicalWidth, double logicalHeight, double requestedScale) throws IOException {
        double width = positiveFinite(logicalWidth);
        double height = positiveFinite(logicalHeight);
        double requested = positiveScale(requestedScale);
        double effective = safeScale(width, height, requested);
        if (effective < minEffectiveScale) {
            throw new IOException("El lienzo excede el límite raster incluso con escalado seguro: "
                    + formatLogical(width, height) + ". Exporta SVG para conservar detalle vectorial.");
        }

        int pixelWidth = pixelDimension(width, effective);
        int pixelHeight = pixelDimension(height, effective);
        long rawBytes = rawBytes(pixelWidth, pixelHeight);
        RasterExportMode mode = rawBytes <= singleImageRawBytes
                ? RasterExportMode.SINGLE_IMAGE
                : RasterExportMode.TILED_STREAMING;
        int tileHeight = mode == RasterExportMode.SINGLE_IMAGE
                ? pixelHeight
                : tileHeight(pixelWidth, pixelHeight);
        boolean adjusted = effective + 1.0e-9 < requested;
        return new RasterExportPlan(pixelWidth, pixelHeight, requested, effective,
                rawBytes, mode, tileHeight, adjusted);
    }

    private double safeScale(double width, double height, double requested) {
        double scale = requested;
        double logicalPixels = width * height;
        if (Double.isFinite(logicalPixels) && logicalPixels > 0.0) {
            scale = Math.min(scale, Math.sqrt(maxOutputPixels / logicalPixels));
        }
        scale = Math.min(scale, maxPixelDimension / width);
        scale = Math.min(scale, maxPixelDimension / height);
        return Math.max(Double.MIN_NORMAL, scale);
    }

    private int tileHeight(int pixelWidth, int pixelHeight) {
        long bytesPerRow = Math.max(4L, (long) pixelWidth * 4L);
        long rows = Math.max(1L, tileRawBytes / bytesPerRow);
        return (int) Math.min(pixelHeight, Math.min(Integer.MAX_VALUE, rows));
    }

    private static double positiveFinite(double value) {
        return Double.isFinite(value) && value > 0.0 ? value : MIN_LOGICAL_SIZE;
    }

    private static double positiveScale(double value) {
        return Double.isFinite(value) && value > 0.0 ? value : 1.0;
    }

    private static int pixelDimension(double logical, double scale) throws IOException {
        double pixels = Math.ceil(Math.max(1.0, logical * scale));
        if (!Double.isFinite(pixels) || pixels > Integer.MAX_VALUE) {
            throw new IOException("La dimensión raster calculada no es representable de forma segura.");
        }
        return (int) pixels;
    }

    private static long rawBytes(int width, int height) throws IOException {
        try {
            return Math.multiplyExact(Math.multiplyExact((long) width, (long) height), 4L);
        } catch (ArithmeticException exception) {
            throw new IOException("El tamaño raster bruto excede el rango soportado.", exception);
        }
    }

    private static String formatLogical(double width, double height) {
        return Math.round(width) + " x " + Math.round(height) + " unidades lógicas";
    }
}
