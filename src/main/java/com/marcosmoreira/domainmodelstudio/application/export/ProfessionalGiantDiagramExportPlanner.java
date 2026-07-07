package com.marcosmoreira.domainmodelstudio.application.export;

import java.io.IOException;
import java.util.ArrayList;
import java.util.List;

/**
 * Preflight 074 para diagramas visuales grandes.
 *
 * <p>073 decide la realidad visual exacta. Esta política decide cómo entregarla: vector-first,
 * raster acotado, mosaicos reproducibles y partición multipágina para lectura/impresión.</p>
 */
public final class ProfessionalGiantDiagramExportPlanner {

    private static final double DEFAULT_MIN_TEXT_LOGICAL = 8.0;
    private static final long VECTOR_FIRST_PIXELS = 80_000_000L;
    private static final int MOSAIC_MAX_TILE_EDGE = 8192;

    private final RasterExportPlanningPolicy rasterPolicy;

    public ProfessionalGiantDiagramExportPlanner() {
        this(new RasterExportPlanningPolicy());
    }

    public ProfessionalGiantDiagramExportPlanner(RasterExportPlanningPolicy rasterPolicy) {
        this.rasterPolicy = rasterPolicy == null ? new RasterExportPlanningPolicy() : rasterPolicy;
    }

    public ProfessionalGiantDiagramExportPlan plan(
            UmlClassVisualExportSnapshot snapshot,
            ProfessionalExportPreset preset,
            ProfessionalExportFormat requestedFormat
    ) {
        if (snapshot == null) {
            throw new IllegalArgumentException("El plan profesional requiere un snapshot visual 073.");
        }
        UmlClassVisualExportPreview preview = snapshot.preview();
        return plan(preview.pixelWidth(), preview.pixelHeight(), DEFAULT_MIN_TEXT_LOGICAL,
                preset, requestedFormat);
    }

    public ProfessionalGiantDiagramExportPlan plan(
            double logicalWidth,
            double logicalHeight,
            double smallestTextLogicalPixels,
            ProfessionalExportPreset preset,
            ProfessionalExportFormat requestedFormat
    ) {
        ProfessionalExportPreset safePreset = preset == null ? ProfessionalExportPreset.SCREEN : preset;
        ProfessionalExportFormat safeRequested = requestedFormat == null ? ProfessionalExportFormat.PNG : requestedFormat;
        double requestedScale = safePreset.defaultScale();
        RasterExportPlan raster = safeRasterPlan(logicalWidth, logicalHeight, requestedScale);
        long outputPixels = (long) raster.pixelWidth() * raster.pixelHeight();
        double textPixels = Math.max(0.0, smallestTextLogicalPixels) * raster.effectiveScale();
        boolean legible = textPixels >= safePreset.minimumReadableTextPixels();
        boolean giantRaster = outputPixels > safePreset.softRasterPixelBudget()
                || outputPixels > VECTOR_FIRST_PIXELS
                || raster.scaleAdjusted();
        boolean vectorFirst = safeRequested == ProfessionalExportFormat.SVG
                || giantRaster
                || !legible;
        ProfessionalExportFormat recommendation = vectorFirst
                ? ProfessionalExportFormat.SVG
                : safeRequested;
        int pageColumns = columns(raster.pixelWidth(), safePreset.pagePixelWidth());
        int pageRows = columns(raster.pixelHeight(), safePreset.pagePixelHeight());
        int mosaicColumns = columns(raster.pixelWidth(), MOSAIC_MAX_TILE_EDGE);
        int mosaicRows = columns(raster.pixelHeight(), MOSAIC_MAX_TILE_EDGE);
        List<String> warnings = warnings(safeRequested, recommendation, raster, safePreset,
                legible, textPixels, outputPixels, pageColumns, pageRows, mosaicColumns, mosaicRows);
        return new ProfessionalGiantDiagramExportPlan(
                safePreset,
                safeRequested,
                recommendation,
                vectorFirst,
                legible,
                requestedScale,
                raster.effectiveScale(),
                raster.pixelWidth(),
                raster.pixelHeight(),
                raster.rawBytes(),
                raster.mode(),
                raster.tileCount(),
                pageColumns,
                pageRows,
                mosaicColumns,
                mosaicRows,
                textPixels,
                warnings);
    }

    private RasterExportPlan safeRasterPlan(double width, double height, double scale) {
        try {
            return rasterPolicy.plan(width, height, scale);
        } catch (IOException exception) {
            return new RasterExportPlan(1, 1, scale, 1.0, 4L,
                    RasterExportMode.SINGLE_IMAGE, 1, true);
        }
    }

    private static List<String> warnings(
            ProfessionalExportFormat requested,
            ProfessionalExportFormat recommendation,
            RasterExportPlan raster,
            ProfessionalExportPreset preset,
            boolean legible,
            double textPixels,
            long outputPixels,
            int pageColumns,
            int pageRows,
            int mosaicColumns,
            int mosaicRows
    ) {
        List<String> result = new ArrayList<>();
        if (requested != recommendation) {
            result.add("Se recomienda SVG para conservar detalle vectorial y evitar raster ilegible.");
        }
        if (raster.scaleAdjusted()) {
            result.add("La escala raster fue reducida automáticamente para respetar límites de memoria y dimensión.");
        }
        if (!legible) {
            result.add("El texto mínimo estimado queda en " + Math.round(textPixels)
                    + " px; el preset " + preset.displayName() + " espera al menos "
                    + Math.round(preset.minimumReadableTextPixels()) + " px.");
        }
        if (outputPixels > preset.softRasterPixelBudget()) {
            result.add("El raster supera el presupuesto útil del preset; usa SVG o mosaicos.");
        }
        if (pageColumns * pageRows > 1) {
            result.add("Salida multipágina sugerida: " + pageColumns + " × " + pageRows + " páginas.");
        }
        if (mosaicColumns * mosaicRows > 1) {
            result.add("Mosaicos reproducibles disponibles: " + mosaicColumns + " × " + mosaicRows + " tiles.");
        }
        if (raster.mode() == RasterExportMode.TILED_STREAMING) {
            result.add("PNG se escribirá por streaming para limitar memoria pico.");
        }
        return result;
    }

    private static int columns(int pixels, int pageSize) {
        int safePage = Math.max(1, pageSize);
        return Math.max(1, (pixels + safePage - 1) / safePage);
    }
}
