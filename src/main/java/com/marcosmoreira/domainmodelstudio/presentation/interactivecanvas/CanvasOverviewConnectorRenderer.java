package com.marcosmoreira.domainmodelstudio.presentation.interactivecanvas;

import com.marcosmoreira.domainmodelstudio.presentation.drawing.DiagramDrawingFacade;
import java.util.List;
import javafx.geometry.Point2D;
import javafx.scene.CacheHint;
import javafx.scene.Node;
import javafx.scene.shape.Polyline;

/** Render mínimo de una relación cuando el zoom no permite editar detalles con precisión. */
final class CanvasOverviewConnectorRenderer {

    private CanvasOverviewConnectorRenderer() {
    }

    static Node render(
            InteractiveCanvasConnector connector,
            InteractiveCanvasModel model,
            DiagramDrawingFacade drawingFacade
    ) {
        List<Point2D> route = model.layoutForNode(connector.sourceNodeId())
                .flatMap(source -> model.layoutForNode(connector.targetNodeId())
                        .map(target -> CanvasConnectorGeometry.edgeToEdgePoints(
                                source, target, model.layoutForConnector(connector.id()), drawingFacade)))
                .orElseGet(List::of);
        Polyline line = new Polyline();
        for (Point2D point : route) {
            line.getPoints().addAll(point.getX(), point.getY());
        }
        line.getStyleClass().add("interactive-canvas-overview-connector");
        if (model.selection().isConnectorSelected(connector.id())) {
            line.getStyleClass().add("interactive-canvas-overview-connector-selected");
        }
        line.setManaged(false);
        line.setMouseTransparent(true);
        line.setCache(true);
        line.setCacheHint(CacheHint.SPEED);
        line.setUserData(connector.id());
        return line;
    }
}
