package com.marcosmoreira.domainmodelstudio.presentation.interactivecanvas;

import com.marcosmoreira.domainmodelstudio.presentation.diagramcanvas.ZoomableDiagramSurface;
import com.marcosmoreira.domainmodelstudio.presentation.drawing.DiagramDrawingFacade;
import java.util.List;
import java.util.function.Supplier;
import javafx.geometry.Point2D;
import javafx.scene.input.MouseButton;
import javafx.scene.input.MouseEvent;

/** Instala el gesto transversal que permite mover filas de conectores desde una ruta horizontal. */
final class CanvasGlobalConnectorMoveGestureInstaller {
    private CanvasGlobalConnectorMoveGestureInstaller() {
    }

    static void install(
            ZoomableDiagramSurface surface,
            InteractiveCanvasAdapter adapter,
            CanvasInteractionCapabilities interactionCapabilities,
            DiagramDrawingFacade drawingFacade,
            CanvasPointMapper pointMapper,
            Supplier<InteractiveCanvasModel> modelSupplier,
            LiveMove liveMove,
            Runnable refreshPreservingViewport
    ) {
        if (!interactionCapabilities.connectorMove()
                || !(adapter instanceof CanvasConnectorMovePort movePort)
                || !(adapter instanceof CanvasConnectorHitTestPort hitTestPort)) {
            return;
        }
        GestureState state = new GestureState();
        CanvasInteractiveTargetPolicy targetPolicy = new CanvasInteractiveTargetPolicy(surface);
        surface.root().addEventFilter(MouseEvent.MOUSE_PRESSED, event -> {
            if (event.getButton() != MouseButton.PRIMARY) return;
            Object picked = event.getPickResult() == null ? null : event.getPickResult().getIntersectedNode();
            if (targetPolicy.blocksConnectorGesture(event.getTarget())
                    || targetPolicy.blocksConnectorGesture(picked)) return;
            Point2D canvasPoint = pointMapper.toCanvasPoint(event.getSceneX(), event.getSceneY());
            String connectorId = nearestMovableHorizontalConnectorAt(
                    canvasPoint, 30.0, adapter, movePort, hitTestPort, modelSupplier.get(), drawingFacade);
            if (connectorId == null) return;
            adapter.selectConnector(connectorId, event.isShiftDown());
            state.anchor = canvasPoint;
            state.connectorId = connectorId;
            surface.root().requestFocus();
            event.consume();
        });
        surface.root().addEventFilter(MouseEvent.MOUSE_DRAGGED, event -> {
            if (!event.isPrimaryButtonDown() || state.anchor == null || state.connectorId == null
                    || !movePort.supportsConnectorMove(state.connectorId)) return;
            Point2D canvasPoint = pointMapper.toCanvasPoint(event.getSceneX(), event.getSceneY());
            double deltaY = canvasPoint.getY() - state.anchor.getY();
            if (Math.abs(deltaY) >= 0.001) {
                liveMove.apply(state.connectorId, movePort, 0.0, deltaY);
                state.anchor = canvasPoint;
            }
            event.consume();
        });
        surface.root().addEventFilter(MouseEvent.MOUSE_RELEASED, event -> {
            if (state.anchor == null || state.connectorId == null) return;
            state.anchor = null;
            state.connectorId = null;
            refreshPreservingViewport.run();
            event.consume();
        });
    }

    private static String nearestMovableHorizontalConnectorAt(
            Point2D canvasPoint,
            double tolerance,
            InteractiveCanvasAdapter adapter,
            CanvasConnectorMovePort movePort,
            CanvasConnectorHitTestPort hitTestPort,
            InteractiveCanvasModel model,
            DiagramDrawingFacade drawingFacade
    ) {
        if (canvasPoint == null || model == null) return null;
        String bestConnectorId = null;
        double bestDistance = Double.MAX_VALUE;
        for (InteractiveCanvasConnector connector : model.visibleConnectors()) {
            if (!movePort.supportsConnectorMove(connector.id())) continue;
            List<Point2D> route = hitTestPort.connectorHitTestRoute(connector, model, drawingFacade).orElse(List.of());
            double distance = distanceToHorizontalSegments(canvasPoint, route);
            if (distance <= tolerance && distance < bestDistance) {
                bestDistance = distance;
                bestConnectorId = connector.id();
            }
        }
        return bestConnectorId;
    }

    private static double distanceToHorizontalSegments(Point2D point, List<Point2D> route) {
        if (point == null || route == null || route.size() < 2) return Double.MAX_VALUE;
        double best = Double.MAX_VALUE;
        for (int index = 0; index < route.size() - 1; index++) {
            Point2D a = route.get(index);
            Point2D b = route.get(index + 1);
            if (Math.abs(a.getY() - b.getY()) > 0.75) continue;
            double minX = Math.min(a.getX(), b.getX()) - 20.0;
            double maxX = Math.max(a.getX(), b.getX()) + 20.0;
            if (point.getX() < minX || point.getX() > maxX) continue;
            double clampedX = Math.max(minX, Math.min(maxX, point.getX()));
            best = Math.min(best, Math.hypot(point.getX() - clampedX, point.getY() - a.getY()));
        }
        return best;
    }

    @FunctionalInterface
    interface LiveMove {
        void apply(String connectorId, CanvasConnectorMovePort movePort, double deltaX, double deltaY);
    }

    private static final class GestureState {
        private Point2D anchor;
        private String connectorId;
    }
}
