package com.marcosmoreira.domainmodelstudio.presentation.interactivecanvas;

/**
 * Presupuesto estable para materialización progresiva de un canvas grande.
 *
 * <p>Los límites acotan nodos JavaFX vivos; no eliminan elementos del modelo ni de la
 * exportación. El nivel operativo se deriva del zoom actual.</p>
 */
public record CanvasVirtualizationSettings(
        int activationElementThreshold,
        double preloadMargin,
        double overviewZoomThreshold,
        double detailZoomThreshold,
        int overviewNodeLimit,
        int balancedNodeLimit,
        int detailNodeLimit,
        int overviewConnectorLimit,
        int balancedConnectorLimit,
        int detailConnectorLimit
) {
    public CanvasVirtualizationSettings {
        requirePositive(activationElementThreshold, "activationElementThreshold");
        requireFiniteNonNegative(preloadMargin, "preloadMargin");
        requirePositiveFinite(overviewZoomThreshold, "overviewZoomThreshold");
        requirePositiveFinite(detailZoomThreshold, "detailZoomThreshold");
        if (detailZoomThreshold <= overviewZoomThreshold) {
            throw new IllegalArgumentException("detailZoomThreshold debe ser mayor que overviewZoomThreshold.");
        }
        requirePositive(overviewNodeLimit, "overviewNodeLimit");
        requirePositive(balancedNodeLimit, "balancedNodeLimit");
        requirePositive(detailNodeLimit, "detailNodeLimit");
        requirePositive(overviewConnectorLimit, "overviewConnectorLimit");
        requirePositive(balancedConnectorLimit, "balancedConnectorLimit");
        requirePositive(detailConnectorLimit, "detailConnectorLimit");
    }

    public static CanvasVirtualizationSettings unbounded() {
        return new CanvasVirtualizationSettings(
                Integer.MAX_VALUE, 0.0, 0.34, 0.86,
                Integer.MAX_VALUE, Integer.MAX_VALUE, Integer.MAX_VALUE,
                Integer.MAX_VALUE, Integer.MAX_VALUE, Integer.MAX_VALUE);
    }

    public static CanvasVirtualizationSettings umlClassDefaults() {
        return new CanvasVirtualizationSettings(
                180,
                360.0,
                0.34,
                0.86,
                56,
                104,
                168,
                72,
                184,
                340
        );
    }

    /** Presupuesto para grafos, comportamiento, arquitectura y demás lienzos especializados. */
    public static CanvasVirtualizationSettings specializedCanvasDefaults() {
        return new CanvasVirtualizationSettings(
                150,
                420.0,
                0.34,
                0.86,
                72,
                128,
                210,
                110,
                240,
                420
        );
    }

    public boolean shouldVirtualize(int nodeCount, int connectorCount) {
        return Math.max(0, nodeCount) + Math.max(0, connectorCount) >= activationElementThreshold;
    }

    public CanvasVirtualizationLevelOfDetail levelForZoom(double zoomFactor) {
        double safeZoom = Double.isFinite(zoomFactor) && zoomFactor > 0.0 ? zoomFactor : 1.0;
        if (safeZoom < overviewZoomThreshold) {
            return CanvasVirtualizationLevelOfDetail.OVERVIEW;
        }
        if (safeZoom >= detailZoomThreshold) {
            return CanvasVirtualizationLevelOfDetail.DETAIL;
        }
        return CanvasVirtualizationLevelOfDetail.BALANCED;
    }

    public int nodeLimit(double zoomFactor) {
        return switch (levelForZoom(zoomFactor)) {
            case OVERVIEW -> overviewNodeLimit;
            case BALANCED -> balancedNodeLimit;
            case DETAIL -> detailNodeLimit;
        };
    }

    public int connectorLimit(double zoomFactor) {
        return switch (levelForZoom(zoomFactor)) {
            case OVERVIEW -> overviewConnectorLimit;
            case BALANCED -> balancedConnectorLimit;
            case DETAIL -> detailConnectorLimit;
        };
    }

    public double effectivePreloadMargin(double zoomFactor) {
        CanvasVirtualizationLevelOfDetail level = levelForZoom(zoomFactor);
        return switch (level) {
            case OVERVIEW -> preloadMargin * 0.65;
            case BALANCED -> preloadMargin;
            case DETAIL -> preloadMargin * 1.35;
        };
    }

    private static void requirePositive(int value, String name) {
        if (value <= 0) {
            throw new IllegalArgumentException(name + " debe ser positivo.");
        }
    }

    private static void requirePositiveFinite(double value, String name) {
        if (!Double.isFinite(value) || value <= 0.0) {
            throw new IllegalArgumentException(name + " debe ser positivo y finito.");
        }
    }

    private static void requireFiniteNonNegative(double value, String name) {
        if (!Double.isFinite(value) || value < 0.0) {
            throw new IllegalArgumentException(name + " debe ser finito y no negativo.");
        }
    }
}
