package com.marcosmoreira.domainmodelstudio.application.export;

/** Presets documentales para entregar diagramas grandes sin producir rasters inútiles. */
public enum ProfessionalExportPreset {
    SCREEN("Pantalla", 1.0, 10.0, 1920, 1080, 24_000_000L),
    PRESENTATION("Presentación", 1.5, 14.0, 3840, 2160, 48_000_000L),
    PRINT("Impresión", 2.0, 18.0, 4960, 7016, 120_000_000L),
    MAXIMUM_RESOLUTION("Máxima resolución", 3.0, 22.0, 10000, 10000, RasterExportPlanningPolicy.DEFAULT_MAX_OUTPUT_PIXELS),
    CUSTOM("Personalizado", 1.0, 12.0, 3840, 2160, RasterExportPlanningPolicy.DEFAULT_MAX_OUTPUT_PIXELS);

    private final String displayName;
    private final double defaultScale;
    private final double minimumReadableTextPixels;
    private final int pagePixelWidth;
    private final int pagePixelHeight;
    private final long softRasterPixelBudget;

    ProfessionalExportPreset(
            String displayName,
            double defaultScale,
            double minimumReadableTextPixels,
            int pagePixelWidth,
            int pagePixelHeight,
            long softRasterPixelBudget
    ) {
        this.displayName = displayName;
        this.defaultScale = defaultScale;
        this.minimumReadableTextPixels = minimumReadableTextPixels;
        this.pagePixelWidth = pagePixelWidth;
        this.pagePixelHeight = pagePixelHeight;
        this.softRasterPixelBudget = softRasterPixelBudget;
    }

    public String displayName() { return displayName; }
    public double defaultScale() { return defaultScale; }
    public double minimumReadableTextPixels() { return minimumReadableTextPixels; }
    public int pagePixelWidth() { return pagePixelWidth; }
    public int pagePixelHeight() { return pagePixelHeight; }
    public long softRasterPixelBudget() { return softRasterPixelBudget; }
}
