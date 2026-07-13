package com.marcosmoreira.domainmodelstudio.presentation.interactivecanvas;

import java.util.ArrayList;
import java.util.List;
import javafx.geometry.Point2D;

/** Separa etiquetas automáticas de relaciones sin alterar sus offsets persistidos. */
final class CanvasConnectorLabelCollisionResolver {

    private static final double[][] OFFSETS = {
            {0, 0}, {0, -30}, {0, 30}, {-44, -30}, {44, -30},
            {-44, 30}, {44, 30}, {0, -60}, {0, 60}, {-88, 0}, {88, 0}
    };
    private final List<CanvasBounds> occupiedLabels = new ArrayList<>();
    private final List<CanvasBounds> foregroundNodes = new ArrayList<>();

    void beginPass(InteractiveCanvasModel model) {
        occupiedLabels.clear();
        foregroundNodes.clear();
        if (model == null) return;
        CanvasLayeringPolicy layering = CanvasLayeringPolicy.standard();
        for (InteractiveCanvasNode node : model.visibleNodes()) {
            if (layering.isContainerLike(node)) continue;
            model.layoutForNode(node.id()).map(CanvasBounds::from)
                    .map(bounds -> bounds.expandedBy(6.0)).ifPresent(foregroundNodes::add);
        }
    }

    Point2D resolve(Point2D anchor, double width, double height) {
        Point2D safeAnchor = anchor == null ? Point2D.ZERO : anchor;
        double safeWidth = Math.max(48.0, width);
        double safeHeight = Math.max(24.0, height);
        CanvasBounds last = boundsAt(safeAnchor, safeWidth, safeHeight, 0.0, 0.0);
        for (double[] offset : OFFSETS) {
            CanvasBounds candidate = boundsAt(safeAnchor, safeWidth, safeHeight, offset[0], offset[1]);
            last = candidate;
            if (!intersectsAny(candidate, foregroundNodes) && !intersectsAny(candidate, occupiedLabels)) {
                occupiedLabels.add(candidate.expandedBy(4.0));
                return new Point2D(candidate.centerX(), candidate.centerY());
            }
        }
        occupiedLabels.add(last.expandedBy(4.0));
        return new Point2D(last.centerX(), last.centerY());
    }

    private static CanvasBounds boundsAt(Point2D anchor, double width, double height, double dx, double dy) {
        return CanvasBounds.of(anchor.getX() + dx - width / 2.0,
                anchor.getY() + dy - height / 2.0, width, height);
    }

    private static boolean intersectsAny(CanvasBounds candidate, List<CanvasBounds> occupied) {
        return occupied.stream().anyMatch(candidate::intersects);
    }
}
