package com.marcosmoreira.domainmodelstudio.presentation.interactivecanvas;

import com.marcosmoreira.domainmodelstudio.domain.layout.ConnectorLayout;
import com.marcosmoreira.domainmodelstudio.domain.layout.NodeLayout;
import com.marcosmoreira.domainmodelstudio.presentation.diagramcanvas.ZoomableDiagramSurface;
import com.marcosmoreira.domainmodelstudio.presentation.drawing.DiagramDrawingFacade;
import com.marcosmoreira.domainmodelstudio.presentation.interactivecanvas.profile.DiagramInteractionProfile;
import java.util.List;
import java.util.Objects;
import java.util.Optional;
import java.util.function.Supplier;
import javafx.geometry.Point2D;
import javafx.scene.Parent;
import javafx.scene.input.MouseButton;
import javafx.scene.input.MouseEvent;

/**
 * Gestos transversales para relaciones dibujadas sobre el lienzo.
 *
 * <p>Cuando una familia desactiva el hit testing directo de líneas para no bloquear
 * el drag de nodos —por ejemplo UML Clases— esta instalación sigue permitiendo
 * seleccionar una relación y agregar puntos intermedios haciendo doble clic sobre
 * un segmento libre del canvas. Si el evento ya pertenece a un nodo, etiqueta o
 * handle, no intercepta nada.</p>
 */
final class CanvasConnectorGestureInstaller {

    private static final double CONNECTOR_HIT_TOLERANCE = 10.0;

    private CanvasConnectorGestureInstaller() {
    }

    static void install(
            ZoomableDiagramSurface surface,
            InteractiveCanvasAdapter adapter,
            DiagramInteractionProfile interactionProfile,
            CanvasInteractionCapabilities interactionCapabilities,
            CanvasPointMapper canvasPointMapper,
            Supplier<InteractiveCanvasModel> modelSupplier,
            DiagramDrawingFacade drawingFacade,
            Runnable refresh
    ) {
        Objects.requireNonNull(surface, "surface");
        Objects.requireNonNull(adapter, "adapter");
        Objects.requireNonNull(interactionProfile, "interactionProfile");
        Objects.requireNonNull(interactionCapabilities, "interactionCapabilities");
        Objects.requireNonNull(canvasPointMapper, "canvasPointMapper");
        Objects.requireNonNull(modelSupplier, "modelSupplier");
        Objects.requireNonNull(refresh, "refresh");

        Parent root = surface.workspaceRoot();
        CanvasInteractiveTargetPolicy targetPolicy = new CanvasInteractiveTargetPolicy(surface);
        ConnectorDragState dragState = new ConnectorDragState();
        root.addEventFilter(MouseEvent.MOUSE_PRESSED, event -> handlePressed(
                surface, adapter, interactionProfile, interactionCapabilities, canvasPointMapper,
                modelSupplier, drawingFacade, targetPolicy, dragState, event));
        root.addEventFilter(MouseEvent.MOUSE_DRAGGED, event -> handleDragged(
                adapter, canvasPointMapper, refresh, dragState, event));
        root.addEventFilter(MouseEvent.MOUSE_RELEASED, event -> handleReleased(
                refresh, dragState, event));
        root.addEventFilter(MouseEvent.MOUSE_CLICKED, event -> handleClicked(
                surface, adapter, interactionProfile, canvasPointMapper, modelSupplier, drawingFacade, refresh, targetPolicy, event));
    }

    private static void handlePressed(
            ZoomableDiagramSurface surface,
            InteractiveCanvasAdapter adapter,
            DiagramInteractionProfile interactionProfile,
            CanvasInteractionCapabilities interactionCapabilities,
            CanvasPointMapper canvasPointMapper,
            Supplier<InteractiveCanvasModel> modelSupplier,
            DiagramDrawingFacade drawingFacade,
            CanvasInteractiveTargetPolicy targetPolicy,
            ConnectorDragState dragState,
            MouseEvent event
    ) {
        if (!canHandleConnectorGesture(interactionProfile, event)) {
            return;
        }
        if (blocksConnectorGesture(targetPolicy, event)) {
            return;
        }
        boolean connectorMoveCandidate = interactionCapabilities.connectorMove();
        if (!isConnectorGestureTarget(targetPolicy, event)
                && !isConnectorVisualTarget(event) && !connectorMoveCandidate) {
            return;
        }
        Point2D canvasPoint = canvasPointMapper.toCanvasPoint(event.getSceneX(), event.getSceneY());
        nearestConnectorAt(surface, adapter, modelSupplier.get(), canvasPoint, drawingFacade).ifPresent(connector -> {
            boolean movable = adapter instanceof CanvasConnectorMovePort movePort
                    && movePort.supportsConnectorMove(connector.id());
            if (interactionProfile.supportsConnectorSelection()) {
                adapter.selectConnector(connector.id(), event.isShiftDown());
                surface.root().requestFocus();
            }
            if (movable) {
                dragState.connectorId = connector.id();
                dragState.anchor = canvasPoint;
                dragState.moved = false;
            }
            // No reconstruir durante press: el target puede ser el hitbox de un módulo.
            // MOUSE_CLICKED consolida selección o doble clic sin perder ese target.
            event.consume();
        });
    }

    private static void handleDragged(
            InteractiveCanvasAdapter adapter,
            CanvasPointMapper canvasPointMapper,
            Runnable refresh,
            ConnectorDragState dragState,
            MouseEvent event
    ) {
        if (!event.isPrimaryButtonDown()
                || dragState.connectorId == null
                || dragState.anchor == null
                || !(adapter instanceof CanvasConnectorMovePort movePort)
                || !movePort.supportsConnectorMove(dragState.connectorId)) {
            return;
        }
        Point2D canvasPoint = canvasPointMapper.toCanvasPoint(event.getSceneX(), event.getSceneY());
        double deltaX = canvasPoint.getX() - dragState.anchor.getX();
        double deltaY = canvasPoint.getY() - dragState.anchor.getY();
        if (Math.abs(deltaX) < 0.001 && Math.abs(deltaY) < 0.001) {
            return;
        }
        movePort.moveConnectorBy(dragState.connectorId, deltaX, deltaY);
        dragState.anchor = canvasPoint;
        dragState.moved = true;
        refresh.run();
        event.consume();
    }

    private static void handleReleased(
            Runnable refresh,
            ConnectorDragState dragState,
            MouseEvent event
    ) {
        if (dragState.connectorId == null) {
            return;
        }
        boolean moved = dragState.moved;
        dragState.clear();
        if (moved) {
            refresh.run();
            event.consume();
        }
    }

    private static void handleClicked(
            ZoomableDiagramSurface surface,
            InteractiveCanvasAdapter adapter,
            DiagramInteractionProfile interactionProfile,
            CanvasPointMapper canvasPointMapper,
            Supplier<InteractiveCanvasModel> modelSupplier,
            DiagramDrawingFacade drawingFacade,
            Runnable refresh,
            CanvasInteractiveTargetPolicy targetPolicy,
            MouseEvent event
    ) {
        if (!canHandleConnectorGesture(interactionProfile, event)
                || blocksConnectorGesture(targetPolicy, event)
                || !isConnectorGestureTarget(targetPolicy, event)) {
            return;
        }
        Point2D canvasPoint = canvasPointMapper.toCanvasPoint(event.getSceneX(), event.getSceneY());
        nearestConnectorAt(surface, adapter, modelSupplier.get(), canvasPoint, drawingFacade).ifPresent(connector -> {
            if (event.getClickCount() >= 2 && interactionProfile.supportsBendPoints() && adapter.supportsBendPoints()) {
                adapter.addBendPoint(connector.id(), canvasPoint.getX(), canvasPoint.getY());
            } else if (interactionProfile.supportsConnectorSelection()) {
                adapter.selectConnector(connector.id(), event.isShiftDown());
            }
            surface.root().requestFocus();
            refresh.run();
            event.consume();
        });
    }

    private static boolean canHandleConnectorGesture(DiagramInteractionProfile profile, MouseEvent event) {
        return event.getButton() == MouseButton.PRIMARY
                && (profile.supportsConnectorSelection() || profile.supportsBendPoints());
    }

    private static boolean isConnectorGestureTarget(CanvasInteractiveTargetPolicy targetPolicy, MouseEvent event) {
        Object target = event.getTarget();
        Object picked = event.getPickResult() == null ? null : event.getPickResult().getIntersectedNode();
        return targetPolicy.allowsConnectorGesture(target) && targetPolicy.allowsConnectorGesture(picked);
    }

    private static boolean blocksConnectorGesture(CanvasInteractiveTargetPolicy targetPolicy, MouseEvent event) {
        Object target = event.getTarget();
        Object picked = event.getPickResult() == null ? null : event.getPickResult().getIntersectedNode();
        return targetPolicy.blocksConnectorGesture(target) || targetPolicy.blocksConnectorGesture(picked);
    }

    private static boolean isConnectorVisualTarget(MouseEvent event) {
        Object target = event.getTarget();
        Object picked = event.getPickResult() == null ? null : event.getPickResult().getIntersectedNode();
        return isConnectorVisualNode(target) || isConnectorVisualNode(picked);
    }

    private static boolean isConnectorVisualNode(Object value) {
        if (!(value instanceof javafx.scene.Node node)) {
            return false;
        }
        if (CanvasInteractionTargetMetadata.resolve(node, null) == CanvasInteractionTargetKind.CONNECTOR) {
            return true;
        }
        javafx.scene.Node current = node;
        while (current != null) {
            Object data = current.getUserData();
            if (data instanceof String id && id.startsWith("behavior-edge:")) {
                return true;
            }
            boolean visual = current.getStyleClass().stream().anyMatch(styleClass -> {
                String normalized = java.util.Objects.toString(styleClass, "").toLowerCase(java.util.Locale.ROOT);
                return normalized.contains("connector")
                        || normalized.contains("sequence-message")
                        || normalized.contains("message-group");
            });
            if (visual) {
                return true;
            }
            current = current.getParent();
        }
        return false;
    }

    private static Optional<InteractiveCanvasConnector> nearestConnectorAt(
            ZoomableDiagramSurface surface,
            InteractiveCanvasAdapter adapter,
            InteractiveCanvasModel model,
            Point2D canvasPoint,
            DiagramDrawingFacade drawingFacade
    ) {
        if (model == null || canvasPoint == null) {
            return Optional.empty();
        }
        double tolerance = CONNECTOR_HIT_TOLERANCE / Math.max(0.25, surface.zoomFactor());
        InteractiveCanvasConnector nearest = null;
        double bestDistance = Double.MAX_VALUE;
        for (InteractiveCanvasConnector connector : model.visibleConnectors()) {
            Optional<NodeLayout> source = model.layoutForNode(connector.sourceNodeId());
            Optional<NodeLayout> target = model.layoutForNode(connector.targetNodeId());
            if (source.isEmpty() || target.isEmpty()) {
                continue;
            }
            List<Point2D> route = connectorRoute(adapter, connector, model, source.get(), target.get(), drawingFacade);
            double distance = distanceToRoute(canvasPoint, route);
            if (distance <= tolerance && distance < bestDistance) {
                nearest = connector;
                bestDistance = distance;
            }
        }
        return Optional.ofNullable(nearest);
    }

    private static List<Point2D> connectorRoute(
            InteractiveCanvasAdapter adapter,
            InteractiveCanvasConnector connector,
            InteractiveCanvasModel model,
            NodeLayout source,
            NodeLayout target,
            DiagramDrawingFacade drawingFacade
    ) {
        if (adapter instanceof CanvasConnectorHitTestPort hitTestPort) {
            Optional<List<Point2D>> specialized = hitTestPort.connectorHitTestRoute(connector, model, drawingFacade);
            if (specialized.isPresent() && specialized.get().size() >= 2) {
                return specialized.get();
            }
        }
        return CanvasConnectorGeometry.edgeToEdgePoints(
                source,
                target,
                model.layoutForConnector(connector.id()),
                drawingFacade);
    }

    private static double distanceToRoute(Point2D point, List<Point2D> route) {
        if (route == null || route.size() < 2) {
            return Double.MAX_VALUE;
        }
        double best = Double.MAX_VALUE;
        for (int index = 0; index < route.size() - 1; index++) {
            best = Math.min(best, distanceToSegment(point, route.get(index), route.get(index + 1)));
        }
        return best;
    }

    private static final class ConnectorDragState {
        private String connectorId;
        private Point2D anchor;
        private boolean moved;

        private void clear() {
            connectorId = null;
            anchor = null;
            moved = false;
        }
    }

    private static double distanceToSegment(Point2D point, Point2D a, Point2D b) {
        double dx = b.getX() - a.getX();
        double dy = b.getY() - a.getY();
        double lengthSquared = dx * dx + dy * dy;
        if (lengthSquared <= 0.0001) {
            return point.distance(a);
        }
        double t = ((point.getX() - a.getX()) * dx + (point.getY() - a.getY()) * dy) / lengthSquared;
        double clamped = Math.max(0.0, Math.min(1.0, t));
        return point.distance(a.getX() + clamped * dx, a.getY() + clamped * dy);
    }
}
