package com.marcosmoreira.domainmodelstudio.presentation.interactivecanvas;

import com.marcosmoreira.domainmodelstudio.domain.layout.NodeLayout;
import com.marcosmoreira.domainmodelstudio.presentation.diagramcanvas.ZoomableDiagramSurface;
import com.marcosmoreira.domainmodelstudio.presentation.drawing.DiagramDrawingFacade;
import com.marcosmoreira.domainmodelstudio.presentation.interactivecanvas.profile.DiagramInteractionProfile;
import java.util.Objects;
import java.util.Set;
import javafx.geometry.Point2D;
import javafx.scene.Node;
import javafx.scene.input.MouseButton;
import javafx.scene.input.MouseEvent;

/**
 * Instala la interacción de nodos del canvas común.
 *
 * <p>La superficie renderiza; este coordinador decide cómo se comporta un nodo ante
 * clic, arrastre, previsualización viva y commit final del layout.</p>
 */
public final class CanvasNodeInteractionCoordinator {

    private final InteractiveCanvasAdapter adapter;
    private final DiagramInteractionProfile interactionProfile;
    private final CanvasInteractionCapabilities interactionCapabilities;
    private final ZoomableDiagramSurface surface;
    private final CanvasNodeDragController nodeDragController;
    private final CanvasNodeVisualRegistry visualRegistry;
    private final CanvasConnectorDragPreviewLayer connectorPreviewLayer;
    private final CanvasNodeDragGhostLayer nodeDragGhostLayer;
    private final CanvasConnectorVisualRegistry connectorVisualRegistry;
    private final DiagramDrawingFacade drawingFacade;
    private final CanvasPointMapper canvasPointMapper;
    private final Runnable refreshPreservingViewport;
    private ActiveNodeGesture activeGesture;

    public CanvasNodeInteractionCoordinator(
            InteractiveCanvasAdapter adapter,
            DiagramInteractionProfile interactionProfile,
            CanvasInteractionCapabilities interactionCapabilities,
            ZoomableDiagramSurface surface,
            CanvasNodeDragController nodeDragController,
            CanvasNodeVisualRegistry visualRegistry,
            CanvasConnectorDragPreviewLayer connectorPreviewLayer,
            CanvasNodeDragGhostLayer nodeDragGhostLayer,
            CanvasConnectorVisualRegistry connectorVisualRegistry,
            DiagramDrawingFacade drawingFacade,
            CanvasPointMapper canvasPointMapper,
            Runnable refreshPreservingViewport
    ) {
        this.adapter = Objects.requireNonNull(adapter, "El adaptador no puede ser null");
        this.interactionProfile = Objects.requireNonNull(interactionProfile, "El perfil de interacción no puede ser null");
        this.interactionCapabilities = Objects.requireNonNull(interactionCapabilities, "Las capacidades no pueden ser null");
        this.surface = Objects.requireNonNull(surface, "La superficie no puede ser null");
        this.nodeDragController = Objects.requireNonNull(nodeDragController, "El controlador de arrastre no puede ser null");
        this.visualRegistry = Objects.requireNonNull(visualRegistry, "El registro visual no puede ser null");
        this.connectorPreviewLayer = Objects.requireNonNull(connectorPreviewLayer, "La previsualización de conectores no puede ser null");
        this.nodeDragGhostLayer = Objects.requireNonNull(nodeDragGhostLayer, "El fantasma de arrastre no puede ser null");
        this.connectorVisualRegistry = Objects.requireNonNull(connectorVisualRegistry, "El registro visual de conectores no puede ser null");
        this.drawingFacade = Objects.requireNonNull(drawingFacade, "La fachada de dibujo no puede ser null");
        this.canvasPointMapper = Objects.requireNonNull(canvasPointMapper, "El mapeador de coordenadas no puede ser null");
        this.refreshPreservingViewport = Objects.requireNonNull(refreshPreservingViewport, "El refresco no puede ser null");
        installCapturedGestureFilters();
    }

    public void install(InteractiveCanvasNode node, Node rendered) {
        // El render kit conoce la geometría real del símbolo. No debemos reemplazar aquí
        // su decisión: una elipse UML usa picking elíptico, mientras un rectángulo usa
        // toda su superficie. Los contenedores handle-only sí deben dejar pasar el fondo.
        if (handleOnlyDrag(rendered)) {
            rendered.setPickOnBounds(false);
        }
        // Contrato de gesto: if (moved) se previsualiza en JavaFX y se confirma
        // una sola vez al soltar; si no hubo movimiento, la selección local queda estable.
        NodeDragGestureState state = new NodeDragGestureState();
        rendered.addEventFilter(MouseEvent.MOUSE_PRESSED, event -> handleNodePressed(node, rendered, state, event));
        rendered.addEventFilter(MouseEvent.MOUSE_DRAGGED, event -> handleNodeDragged(node, rendered, state, event));
        rendered.addEventFilter(MouseEvent.MOUSE_RELEASED, event -> handleNodeReleased(node, rendered, state, event));
        rendered.addEventFilter(MouseEvent.MOUSE_CLICKED, event -> {
            if (event.getButton() == MouseButton.PRIMARY) {
                if (event.getClickCount() >= 2
                        && adapter instanceof CanvasNodeDoubleClickPort doubleClickPort
                        && doubleClickPort.handleNodeDoubleClick(node.id(), interactionRole(event, rendered))) {
                    refreshPreservingViewport.run();
                }
                event.consume();
            }
        });
    }

    private String interactionRole(MouseEvent event, Node renderedRoot) {
        Object target = event.getTarget();
        if (!(target instanceof Node node)) {
            return "";
        }
        Node current = node;
        while (current != null && current != renderedRoot) {
            Object role = current.getProperties().get("canvasInteractionRole");
            if (role instanceof String value && !value.isBlank()) {
                return value;
            }
            current = current.getParent();
        }
        return "";
    }

    private void handleNodePressed(InteractiveCanvasNode node, Node rendered, NodeDragGestureState state, MouseEvent event) {
        if (event.getButton() != MouseButton.PRIMARY) {
            return;
        }
        surface.root().requestFocus();
        if (adapter instanceof CanvasRelationshipCreationPort relationshipPort
                && relationshipPort.relationshipCreationActive()
                && relationshipPort.handleRelationshipNodeClick(node.id())) {
            event.consume();
            return;
        }
        Point2D canvasPoint = canvasPointMapper.toCanvasPoint(event.getSceneX(), event.getSceneY());
        // Si el nodo ya pertenece a una selección múltiple, no la destruimos al
        // iniciar el drag: el gesto debe arrastrar todo el grupo seleccionado.
        boolean preserveSelectionGroup = shouldPreserveSelectionGroup(node.id(), event.isShiftDown());
        if (!preserveSelectionGroup) {
            adapter.selectNode(node.id(), event.isShiftDown());
        }
        boolean additiveOrGroup = event.isShiftDown() || preserveSelectionGroup;
        visualRegistry.markSelectedNodeLocally(node.id(), event.isShiftDown() || preserveSelectionGroup);
        visualRegistry.markActiveNodeLocally(node.id(), additiveOrGroup);
        if (!interactionCapabilities.nodeDragging()) {
            refreshPreservingViewport.run();
            event.consume();
            return;
        }
        beginNodeDrag(node, rendered, state, canvasPoint, event.isShiftDown());
        activeGesture = new ActiveNodeGesture(node, rendered, state);
        event.consume();
    }

    /**
     * Sigue el gesto desde la raíz estable del workspace. Aunque una selección externa
     * reconstruya el nodo que recibió el press, la sesión conserva su identidad hasta release.
     */
    private void installCapturedGestureFilters() {
        surface.workspaceRoot().addEventFilter(MouseEvent.MOUSE_DRAGGED, event -> {
            ActiveNodeGesture gesture = activeGesture;
            if (gesture != null) handleNodeDragged(gesture.node, gesture.rendered, gesture.state, event);
        });
        surface.workspaceRoot().addEventFilter(MouseEvent.MOUSE_RELEASED, event -> {
            ActiveNodeGesture gesture = activeGesture;
            if (gesture == null) return;
            handleNodeReleased(gesture.node, gesture.rendered, gesture.state, event);
            if (!gesture.state.dragActive) activeGesture = null;
        });
    }


    private boolean shouldPreserveSelectionGroup(String nodeId, boolean additiveGesture) {
        if (additiveGesture) {
            return false;
        }
        InteractiveCanvasSelection selection = adapter.selection();
        Set<String> selectedNodeIds = selection.selectedNodeIds();
        boolean grouped = selectedNodeIds.size() > 1
                || !selection.selectedConnectorIds().isEmpty()
                || !selection.selectedBendPoints().isEmpty();
        return grouped && selectedNodeIds.contains(nodeId);
    }

    private void beginNodeDrag(
            InteractiveCanvasNode node,
            Node rendered,
            NodeDragGestureState state,
            Point2D canvasPoint,
            boolean additive
    ) {
        nodeDragController.begin(node.id(), canvasPoint.getX(), canvasPoint.getY(), additive);
        state.dragActive = true;
        state.dragStart = canvasPoint;
        state.dragPreviewAnchor[0] = canvasPoint;
        state.dragLayoutAtStart = adapter.layoutForNode(node.id()).orElse(null);
        state.dragTotal[0] = 0.0;
        state.dragTotal[1] = 0.0;
        state.deferredCommit = interactionCapabilities.deferredCommit();
        state.livePreviewActive = interactionCapabilities.livePreview()
                && beginLivePreviewIfSupported(node.id(), canvasPoint);
        visualRegistry.clearDragPreviewTranslations(node.id(), rendered);
        nodeDragGhostLayer.clear();
    }

    private void handleNodeDragged(InteractiveCanvasNode node, Node rendered, NodeDragGestureState state, MouseEvent event) {
        if (!event.isPrimaryButtonDown() || !interactionCapabilities.nodeDragging() || !state.dragActive) {
            return;
        }
        Point2D canvasPoint = canvasPointMapper.toCanvasPoint(event.getSceneX(), event.getSceneY());
        state.dragTotal[0] = canvasPoint.getX() - state.dragStart.getX();
        state.dragTotal[1] = canvasPoint.getY() - state.dragStart.getY();
        constrainDrag(state.dragTotal);
        if (state.livePreviewActive && adapter instanceof CanvasLivePreviewPort livePreviewPort) {
            livePreviewPort.updatePreview(node.id(), canvasPoint.getX(), canvasPoint.getY());
            event.consume();
            return;
        }
        if (!state.deferredCommit) {
            nodeDragController.dragTo(canvasPoint.getX(), canvasPoint.getY());
        }
        // Mantener las instancias JavaFX vivas durante el gesto. Para los diagramas
        // especializados el proyecto no se reemplaza hasta MOUSE_RELEASED.
        if (state.deferredCommit) {
            nodeDragGhostLayer.show(node.id(), state.dragTotal[0], state.dragTotal[1]);
            if (adapter.connectors().size() <= 24) {
                connectorPreviewLayer.show(node.id(), state.dragTotal[0], state.dragTotal[1]);
            } else {
                connectorPreviewLayer.clear();
            }
        } else {
            visualRegistry.previewNodeDrag(node.id(), rendered, state.dragPreviewAnchor, canvasPoint);
            updateLiveConnectorRoutesDuringNodeDrag();
            connectorPreviewLayer.clear();
        }
        event.consume();
    }

    private void updateLiveConnectorRoutesDuringNodeDrag() {
        connectorVisualRegistry.updateLiveRoutesForMovedNodes(
                adapter.selection().selectedNodeIds(),
                adapter,
                drawingFacade
        );
    }

    private void handleNodeReleased(InteractiveCanvasNode node, Node rendered, NodeDragGestureState state, MouseEvent event) {
        if (!state.dragActive) {
            return;
        }
        state.dragActive = false;
        nodeDragController.end();
        if (state.livePreviewActive && adapter instanceof CanvasLivePreviewPort livePreviewPort) {
            finishLivePreview(state, livePreviewPort);
        } else {
            finishStandardDrag(node, rendered, state);
        }
        event.consume();
    }

    private void finishLivePreview(NodeDragGestureState state, CanvasLivePreviewPort livePreviewPort) {
        if (state.moved()) {
            livePreviewPort.commitPreview();
            adapter.markDirty();
        } else {
            livePreviewPort.cancelPreview();
        }
        state.livePreviewActive = false;
        nodeDragGhostLayer.clear();
        connectorPreviewLayer.clear();
    }

    private void finishStandardDrag(InteractiveCanvasNode node, Node rendered, NodeDragGestureState state) {
        nodeDragGhostLayer.clear();
        if (state.moved()) {
            if (state.deferredCommit) {
                commitNodeMove(node.id(), state.dragLayoutAtStart, state.dragTotal);
            }
            // El modo diferido confirma aquí una sola vez; un perfil continuo futuro
            // habrá actualizado el layout durante MOUSE_DRAGGED y no debe duplicarlo.
            visualRegistry.resetDragPreviewTranslations(node.id(), rendered);
            connectorPreviewLayer.clear();
            refreshPreservingViewport.run();
            return;
        }
        visualRegistry.resetDragPreviewTranslations(node.id(), rendered);
        connectorPreviewLayer.clear();
        // Clic sin movimiento: no reconstruimos el canvas; la selección semántica ya
        // quedó actualizada y la marca local permanece estable sin parpadeo.
    }

    private void commitNodeMove(String draggedNodeId, NodeLayout layoutAtStart, double[] dragTotal) {
        Set<String> selectedNodeIds = adapter.selection().selectedNodeIds();
        if (selectedNodeIds.contains(draggedNodeId)) {
            adapter.moveSelectedNodesBy(dragTotal[0], dragTotal[1]);
            return;
        }
        moveDraggedNodeOrSelection(draggedNodeId, layoutAtStart, dragTotal[0], dragTotal[1]);
    }

    private void moveDraggedNodeOrSelection(String draggedNodeId, NodeLayout layoutAtStart, double deltaX, double deltaY) {
        Set<String> selected = adapter.selection().selectedNodeIds();
        if (selected.contains(draggedNodeId)) {
            adapter.moveSelectedNodesBy(deltaX, deltaY);
            return;
        }
        if (layoutAtStart != null) {
            adapter.moveNode(draggedNodeId, layoutAtStart.x() + deltaX, layoutAtStart.y() + deltaY);
            return;
        }
        adapter.moveSelectedNodesBy(deltaX, deltaY);
    }

    private boolean beginLivePreviewIfSupported(String nodeId, Point2D canvasPoint) {
        if (!(adapter instanceof CanvasLivePreviewPort livePreviewPort) || !livePreviewPort.supportsLivePreview()) {
            return false;
        }
        livePreviewPort.beginPreview(nodeId, canvasPoint.getX(), canvasPoint.getY());
        return true;
    }

    private void constrainDrag(double[] dragTotal) {
        switch (interactionCapabilities.nodeDragMode()) {
            case HORIZONTAL_ONLY -> dragTotal[1] = 0.0;
            case VERTICAL_ONLY -> dragTotal[0] = 0.0;
            default -> { }
        }
    }

    private static boolean handleOnlyDrag(Node rendered) {
        return rendered != null && rendered.getStyleClass().contains("interactive-canvas-handle-only-node");
    }

    private static final class NodeDragGestureState {
        private Point2D dragStart;
        private final Point2D[] dragPreviewAnchor = new Point2D[1];
        private NodeLayout dragLayoutAtStart;
        private final double[] dragTotal = new double[2];
        private boolean dragActive;
        private boolean livePreviewActive;
        private boolean deferredCommit;

        private boolean moved() {
            return Math.abs(dragTotal[0]) >= 0.5 || Math.abs(dragTotal[1]) >= 0.5;
        }

    }

    private static final class ActiveNodeGesture {
        private final InteractiveCanvasNode node;
        private final Node rendered;
        private final NodeDragGestureState state;

        private ActiveNodeGesture(InteractiveCanvasNode node, Node rendered, NodeDragGestureState state) {
            this.node = node;
            this.rendered = rendered;
            this.state = state;
        }
    }
}
