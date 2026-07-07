package com.marcosmoreira.domainmodelstudio.application.visual;

/** Política determinista que convierte zoom geométrico en nivel de detalle semántico. */
public final class UmlClassSemanticZoomPolicy {

    public static final double OVERVIEW_MAX_ZOOM = 0.36;
    public static final double DETAIL_MIN_ZOOM = 0.64;

    public UmlClassSemanticZoomLevel levelFor(double zoomFactor) {
        if (!Double.isFinite(zoomFactor) || zoomFactor <= 0.0) {
            throw new IllegalArgumentException("El zoom semántico debe ser positivo y finito");
        }
        if (zoomFactor <= OVERVIEW_MAX_ZOOM) {
            return UmlClassSemanticZoomLevel.OVERVIEW;
        }
        if (zoomFactor < DETAIL_MIN_ZOOM) {
            return UmlClassSemanticZoomLevel.STRUCTURE;
        }
        return UmlClassSemanticZoomLevel.DETAIL;
    }
}
