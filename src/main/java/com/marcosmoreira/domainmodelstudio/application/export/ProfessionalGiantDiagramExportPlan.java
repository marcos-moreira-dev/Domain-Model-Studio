package com.marcosmoreira.domainmodelstudio.application.export;

import java.util.List;
import java.util.Locale;

/** Resultado de preflight 074 para una exportación visual grande. */
public record ProfessionalGiantDiagramExportPlan(
        ProfessionalExportPreset preset,
        ProfessionalExportFormat requestedFormat,
        ProfessionalExportFormat recommendedFormat,
        boolean vectorFirst,
        boolean rasterLegible,
        double requestedScale,
        double effectiveRasterScale,
        int pixelWidth,
        int pixelHeight,
        long rawRasterBytes,
        RasterExportMode rasterMode,
        int rasterTileCount,
        int pageColumns,
        int pageRows,
        int mosaicColumns,
        int mosaicRows,
        double smallestReadableTextPixels,
        List<String> warnings
) {
    public ProfessionalGiantDiagramExportPlan {
        preset = preset == null ? ProfessionalExportPreset.SCREEN : preset;
        requestedFormat = requestedFormat == null ? ProfessionalExportFormat.PNG : requestedFormat;
        recommendedFormat = recommendedFormat == null ? requestedFormat : recommendedFormat;
        requestedScale = finitePositive(requestedScale, preset.defaultScale());
        effectiveRasterScale = finitePositive(effectiveRasterScale, requestedScale);
        pixelWidth = Math.max(1, pixelWidth);
        pixelHeight = Math.max(1, pixelHeight);
        rawRasterBytes = Math.max(4L, rawRasterBytes);
        rasterMode = rasterMode == null ? RasterExportMode.SINGLE_IMAGE : rasterMode;
        rasterTileCount = Math.max(1, rasterTileCount);
        pageColumns = Math.max(1, pageColumns);
        pageRows = Math.max(1, pageRows);
        mosaicColumns = Math.max(1, mosaicColumns);
        mosaicRows = Math.max(1, mosaicRows);
        smallestReadableTextPixels = Math.max(0.0, smallestReadableTextPixels);
        warnings = List.copyOf(warnings == null ? List.of() : warnings);
    }

    public int pageCount() { return pageColumns * pageRows; }
    public int mosaicTileCount() { return mosaicColumns * mosaicRows; }
    public boolean recommendsDifferentFormat() { return requestedFormat != recommendedFormat; }

    public String summary() {
        return recommendedFormat + " · " + pixelWidth + " × " + pixelHeight + " px · "
                + String.format(Locale.ROOT, "%.1f MiB", rawRasterBytes / 1024.0 / 1024.0)
                + " · páginas " + pageColumns + "×" + pageRows
                + " · mosaicos " + mosaicColumns + "×" + mosaicRows;
    }

    private static double finitePositive(double value, double fallback) {
        return Double.isFinite(value) && value > 0.0 ? value : fallback;
    }
}
