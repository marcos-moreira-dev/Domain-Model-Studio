package com.marcosmoreira.domainmodelstudio.application.visual;

import java.util.List;

/** Parámetros acotados del layout; permiten perfiles sin duplicar el algoritmo. */
public record GraphLayoutRequest(
        List<GraphLayoutNode> nodes,
        List<GraphLayoutEdge> edges,
        Mode mode,
        double horizontalGap,
        double verticalGap,
        int targetRows
) {
    public GraphLayoutRequest {
        nodes = List.copyOf(nodes == null ? List.of() : nodes);
        edges = List.copyOf(edges == null ? List.of() : edges);
        mode = mode == null ? Mode.HIERARCHICAL : mode;
        horizontalGap = finitePositive(horizontalGap, 150.0);
        verticalGap = finitePositive(verticalGap, 110.0);
        targetRows = Math.max(3, targetRows);
    }

    private static double finitePositive(double value, double fallback) {
        return Double.isFinite(value) && value > 0.0 ? value : fallback;
    }

    public enum Mode { HIERARCHICAL, ORGANIC }
}
