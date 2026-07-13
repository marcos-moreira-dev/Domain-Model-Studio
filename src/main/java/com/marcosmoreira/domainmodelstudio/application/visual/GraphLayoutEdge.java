package com.marcosmoreira.domainmodelstudio.application.visual;

/** Arista neutral con peso estructural; no altera la semántica persistida. */
public record GraphLayoutEdge(String id, String sourceId, String targetId, double weight, boolean directed) {
    public GraphLayoutEdge {
        id = text(id, "id");
        sourceId = text(sourceId, "sourceId");
        targetId = text(targetId, "targetId");
        weight = Double.isFinite(weight) && weight > 0.0 ? weight : 1.0;
    }

    private static String text(String value, String field) {
        String normalized = java.util.Objects.requireNonNullElse(value, "").strip();
        if (normalized.isBlank()) throw new IllegalArgumentException(field + " no puede estar vacío.");
        return normalized;
    }
}
