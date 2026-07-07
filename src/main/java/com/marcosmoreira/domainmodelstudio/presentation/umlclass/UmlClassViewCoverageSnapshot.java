package com.marcosmoreira.domainmodelstudio.presentation.umlclass;

import com.marcosmoreira.domainmodelstudio.application.visual.UmlClassSemanticZoomLevel;

/**
 * Explica cuánta semántica UML existe, cuánta pertenece a la vista activa y
 * cuánta se materializa realmente como cajas o relaciones individuales.
 */
public record UmlClassViewCoverageSnapshot(
        String viewLabel,
        int totalClasses,
        int classesInView,
        int classesAfterFilters,
        int renderedClasses,
        int aggregatedClasses,
        int summarizedModules,
        int projectedRelations,
        int summarizedRelations,
        int hiddenByView,
        int hiddenByFilters,
        UmlClassSemanticZoomLevel zoomLevel
) {
    public UmlClassViewCoverageSnapshot {
        viewLabel = normalizeOrDefault(viewLabel, "Todas las vistas");
        totalClasses = nonNegative(totalClasses);
        classesInView = bounded(classesInView, totalClasses);
        classesAfterFilters = bounded(classesAfterFilters, classesInView);
        renderedClasses = bounded(renderedClasses, classesAfterFilters);
        aggregatedClasses = bounded(aggregatedClasses, Math.max(0, classesAfterFilters - renderedClasses));
        summarizedModules = nonNegative(summarizedModules);
        projectedRelations = nonNegative(projectedRelations);
        summarizedRelations = nonNegative(summarizedRelations);
        hiddenByView = bounded(hiddenByView, totalClasses);
        hiddenByFilters = bounded(hiddenByFilters, classesInView);
        zoomLevel = zoomLevel == null ? UmlClassSemanticZoomLevel.DETAIL : zoomLevel;
    }

    /** Constructor de compatibilidad para snapshots previos a la Tanda 072. */
    public UmlClassViewCoverageSnapshot(
            String viewLabel, int totalClasses, int classesInView, int classesAfterFilters,
            int renderedClasses, int aggregatedClasses, int summarizedModules,
            int hiddenByView, int hiddenByFilters, UmlClassSemanticZoomLevel zoomLevel
    ) {
        this(viewLabel, totalClasses, classesInView, classesAfterFilters, renderedClasses,
                aggregatedClasses, summarizedModules, 0, 0, hiddenByView, hiddenByFilters, zoomLevel);
    }

    /** Constructor de compatibilidad para snapshots previos a la Tanda 068. */
    public UmlClassViewCoverageSnapshot(
            String viewLabel, int totalClasses, int classesInView, int classesAfterFilters,
            int renderedClasses, int aggregatedClasses, int hiddenByView, int hiddenByFilters,
            UmlClassSemanticZoomLevel zoomLevel
    ) {
        this(viewLabel, totalClasses, classesInView, classesAfterFilters, renderedClasses,
                aggregatedClasses, 0, 0, 0, hiddenByView, hiddenByFilters, zoomLevel);
    }

    public static UmlClassViewCoverageSnapshot empty() {
        return new UmlClassViewCoverageSnapshot(
                "Sin vista activa", 0, 0, 0, 0, 0, 0, 0, 0, 0, 0, UmlClassSemanticZoomLevel.DETAIL);
    }

    public String compactSummary() {
        return "Vista " + viewLabel + " · " + metricsSummary();
    }

    public String metricsSummary() {
        StringBuilder text = new StringBuilder()
                .append(totalClasses).append(" en modelo · ")
                .append(classesInView).append(" incluidas por ").append(viewLabel);
        if (hiddenByFilters > 0) {
            text.append(" · ").append(classesAfterFilters).append(" tras filtros");
        }
        text.append(" · ").append(renderedClasses).append(" individuales");
        if (aggregatedClasses > 0) {
            text.append(" · ").append(aggregatedClasses).append(" resumidas en ")
                    .append(summarizedModules).append(summarizedModules == 1 ? " módulo" : " módulos");
        }
        if (projectedRelations > 0) {
            text.append(" · ").append(projectedRelations).append(" relaciones visibles");
        }
        if (summarizedRelations > 0) {
            text.append(" · ").append(summarizedRelations).append(" relaciones resumidas");
        }
        return text.toString();
    }

    public String detailSummary() {
        return "Vista activa: " + viewLabel
                + "\nClases totales del modelo: " + totalClasses
                + "\nClases incluidas por la vista: " + classesInView
                + "\nClases tras búsqueda/filtros: " + classesAfterFilters
                + "\nClases dibujadas individualmente: " + renderedClasses
                + "\nClases resumidas en agregados: " + aggregatedClasses
                + "\nMódulos que resumen clases: " + summarizedModules
                + "\nRelaciones visibles proyectadas: " + projectedRelations
                + "\nRelaciones fuente resumidas: " + summarizedRelations
                + "\nOcultas por la vista: " + hiddenByView
                + "\nOcultas por filtros: " + hiddenByFilters
                + "\nZoom semántico: " + zoomDisplayName();
    }

    public String zoomDisplayName() {
        return switch (zoomLevel) {
            case OVERVIEW -> "Resumen por módulos";
            case STRUCTURE -> "Estructura de clases";
            case DETAIL -> "Detalle UML";
        };
    }

    public boolean hasAggregation() { return aggregatedClasses > 0; }
    public boolean hasRelationSummaries() { return summarizedRelations > 0; }
    private static int nonNegative(int value) { return Math.max(0, value); }
    private static int bounded(int value, int max) { return Math.min(nonNegative(value), nonNegative(max)); }

    private static String normalizeOrDefault(String value, String fallback) {
        String normalized = value == null ? "" : value.strip();
        return normalized.isBlank() ? fallback : normalized;
    }
}
