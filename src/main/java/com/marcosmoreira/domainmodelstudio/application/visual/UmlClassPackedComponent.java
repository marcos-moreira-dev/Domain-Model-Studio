package com.marcosmoreira.domainmodelstudio.application.visual;

import java.util.List;

/** Rectángulo final de una subgráfica empaquetada. */
public record UmlClassPackedComponent(
        String id,
        List<String> classIds,
        double x,
        double y,
        double width,
        double height
) {
    public UmlClassPackedComponent {
        id = id == null ? "" : id;
        classIds = List.copyOf(classIds == null ? List.of() : classIds);
        if (!Double.isFinite(x) || !Double.isFinite(y) || !Double.isFinite(width) || !Double.isFinite(height)
                || x < 0.0 || y < 0.0 || width <= 0.0 || height <= 0.0) {
            throw new IllegalArgumentException("Bounds packed inválidos.");
        }
    }

    public double right() { return x + width; }
    public double bottom() { return y + height; }
}
