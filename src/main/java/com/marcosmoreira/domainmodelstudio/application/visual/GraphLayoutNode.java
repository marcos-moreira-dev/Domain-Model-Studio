package com.marcosmoreira.domainmodelstudio.application.visual;

/** Nodo neutral consumido por el motor matemático transversal. */
public record GraphLayoutNode(
        String id,
        double width,
        double height,
        int preferredLayer,
        int semanticLane
) {
    public GraphLayoutNode {
        id = java.util.Objects.requireNonNullElse(id, "").strip();
        if (id.isBlank()) throw new IllegalArgumentException("El nodo de layout requiere ID.");
        if (!Double.isFinite(width) || width <= 0.0) throw new IllegalArgumentException("Ancho inválido.");
        if (!Double.isFinite(height) || height <= 0.0) throw new IllegalArgumentException("Alto inválido.");
        preferredLayer = Math.max(-1, preferredLayer);
        semanticLane = Integer.compare(semanticLane, 0);
    }

    public static GraphLayoutNode automatic(String id, double width, double height) {
        return new GraphLayoutNode(id, width, height, -1, 0);
    }
}
