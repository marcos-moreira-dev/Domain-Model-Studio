package com.marcosmoreira.domainmodelstudio.application.visual;

import java.util.Map;

/** Resultado determinista con métricas básicas para comparar candidatos. */
public record GraphLayoutResult(
        Map<String, ForceDirectedGraphLayoutPolicy.Position> positions,
        int crossings,
        int overlaps,
        double totalEdgeLength,
        double score
) {
    public GraphLayoutResult {
        positions = Map.copyOf(positions == null ? Map.of() : positions);
        crossings = Math.max(0, crossings);
        overlaps = Math.max(0, overlaps);
        totalEdgeLength = Math.max(0.0, totalEdgeLength);
        score = Double.isFinite(score) ? score : Double.MAX_VALUE;
    }
}
