package com.marcosmoreira.domainmodelstudio.presentation.interactivecanvas;
import com.marcosmoreira.domainmodelstudio.domain.layout.NodeLayout;
import com.marcosmoreira.domainmodelstudio.domain.style.ElementStyle;
import com.marcosmoreira.domainmodelstudio.presentation.diagramcanvas.ZoomableDiagramSurface;
import com.marcosmoreira.domainmodelstudio.presentation.drawing.DiagramDrawingFacade;
import com.marcosmoreira.domainmodelstudio.presentation.interactivecanvas.profile.DiagramInteractionProfile;
import com.marcosmoreira.domainmodelstudio.presentation.interactivecanvas.profile.DiagramInteractionProfileResolver;
import java.util.ArrayList;
import java.util.List;
import java.util.Objects;
import java.util.function.Consumer;
import javafx.geometry.Bounds;
import javafx.geometry.Point2D;
import javafx.scene.Node;
import javafx.scene.Parent;
import javafx.scene.input.MouseButton;
import javafx.scene.input.MouseEvent;
import javafx.scene.shape.Rectangle;
import javafx.scene.shape.Polyline;
import javafx.scene.paint.Color;
/**
 * Vista JavaFX transversal que renderiza un modelo interactivo sobre una superficie zoomable.
 *
 * <p>Coordina capas, selección, arrastre, bendpoints y refresco mediante adaptadores, sin conocer
 * la semántica concreta de UML, C4, BPMN, grafo libre o Grafo lógico. Evita que el canvas escriba directamente sobre el dominio y delega fallos hacia {@link CanvasRenderFailurePort}.</p>
 */
public final class InteractiveCanvasSurfaceView {
    private final InteractiveCanvasAdapter adapter;
    private final InteractiveCanvasRenderKit renderKit;
    private final DiagramDrawingFacade drawingFacade;
    private final DiagramInteractionProfile interactionProfile;
    private final CanvasInteractionCapabilities interactionCapabilities;
    private final boolean endpointDraggingEnabled;
    private final ZoomableDiagramSurface surface;
    private final CanvasLayeringPolicy layeringPolicy = CanvasLayeringPolicy.standard();
    private final CanvasAreaSelectionController areaSelectionController;
    private final CanvasBendPointController bendPointController;
    private final CanvasResizeHandleLayer resizeHandleLayer;
    private final CanvasNodeVisualRegistry nodeVisualRegistry;
    private final CanvasConnectorVisualRegistry connectorVisualRegistry;
    private final CanvasNodeInteractionCoordinator nodeInteractionCoordinator;
    private final CanvasConnectorLabelOverlayRenderer connectorLabelOverlayRenderer;
    private final CanvasBendPointHandleRenderer bendPointHandleRenderer;
    private final CanvasRenderFailureHandler renderFailureHandler;
    private final InteractiveCanvasRenderCoordinator renderCoordinator;
    private final CanvasViewportVirtualizationSupport viewportVirtualizationSupport;
    private final Rectangle selectionRectangle = new Rectangle();
    private InteractiveCanvasModel currentModel = new InteractiveCanvasModel(List.of(), List.of(), InteractiveCanvasSelection.empty());
    private Point2D connectorDragAnchor;
    private String connectorDragId;
    private long renderSequence; private Consumer<CanvasRenderMetricsSnapshot> renderMetricsListener = ignored -> { };
    public InteractiveCanvasSurfaceView(InteractiveCanvasAdapter adapter) {
        this(adapter, new DefaultInteractiveCanvasRenderKit(), new ZoomableDiagramSurface());
    }
    public InteractiveCanvasSurfaceView(
            InteractiveCanvasAdapter adapter,
            InteractiveCanvasRenderKit renderKit,
            ZoomableDiagramSurface surface
    ) {
        this(
                adapter,
                renderKit,
                surface,
                DiagramInteractionProfileResolver.resolve(Objects.requireNonNull(adapter, "El adaptador no puede ser null").diagramTypeId())
        );
    }
    public InteractiveCanvasSurfaceView(
            InteractiveCanvasAdapter adapter,
            InteractiveCanvasRenderKit renderKit,
            ZoomableDiagramSurface surface,
            DiagramInteractionProfile interactionProfile
    ) {
        this.adapter = Objects.requireNonNull(adapter, "El adaptador no puede ser null");
        this.renderKit = Objects.requireNonNull(renderKit, "El render kit no puede ser null");
        this.surface = Objects.requireNonNull(surface, "La superficie no puede ser null");
        this.interactionProfile = Objects.requireNonNull(interactionProfile, "El perfil de interacción no puede ser null");
        this.interactionCapabilities = CanvasInteractionCapabilityResolver.resolve(this.adapter, this.interactionProfile);
        this.endpointDraggingEnabled = CanvasEndpointInteractionPolicy.isEndpointDraggingEnabled(this.interactionProfile, this.adapter);
        this.drawingFacade = DiagramDrawingFacade.defaults();
        this.renderFailureHandler = new CanvasRenderFailureHandler(adapter, surface, () -> renderSequence++);
        CanvasNodeDragController nodeDragController = new CanvasNodeDragController(adapter);
        this.areaSelectionController = new CanvasAreaSelectionController(adapter);
        this.bendPointController = new CanvasBendPointController(adapter);
        CanvasConnectorLabelController connectorLabelController = adapter instanceof CanvasConnectorLabelPort labelPort
                ? new CanvasConnectorLabelController(labelPort, adapter)
                : null;
        CanvasResizePort resizePort = adapter instanceof CanvasResizePort port ? port : null;
        this.resizeHandleLayer = new CanvasResizeHandleLayer(
                resizePort,
                interactionProfile,
                this::canvasPoint,
                this::refreshPreservingViewport,
                surface.layers().livePreviewLayer()
        );
        this.nodeVisualRegistry = new CanvasNodeVisualRegistry(adapter);
        this.connectorVisualRegistry = new CanvasConnectorVisualRegistry();
        CanvasConnectorDragPreviewLayer connectorPreviewLayer = new CanvasConnectorDragPreviewLayer(
                adapter,
                surface.layers().livePreviewLayer(),
                drawingFacade,
                connectorVisualRegistry
        );
        CanvasNodeDragGhostLayer nodeDragGhostLayer = new CanvasNodeDragGhostLayer(adapter, surface.layers().livePreviewLayer());
        this.nodeInteractionCoordinator = new CanvasNodeInteractionCoordinator(
                adapter,
                interactionProfile,
                interactionCapabilities,
                surface,
                nodeDragController,
                nodeVisualRegistry,
                connectorPreviewLayer, nodeDragGhostLayer,
                connectorVisualRegistry,
                drawingFacade,
                this::canvasPoint,
                this::refreshPreservingViewport
        ); this.connectorLabelOverlayRenderer = new CanvasConnectorLabelOverlayRenderer(
                adapter,
                interactionProfile,
                drawingFacade,
                connectorLabelController,
                this::canvasPoint,
                this::refreshPreservingViewport,
                surface.root()::requestFocus
        );
        this.bendPointHandleRenderer = new CanvasBendPointHandleRenderer(
                adapter,
                interactionProfile,
                surface,
                bendPointController,
                this::canvasPoint,
                this::refreshPreservingViewport,
                connectorVisualRegistry,
                drawingFacade
        );
        this.renderCoordinator = new InteractiveCanvasRenderCoordinator(
                this, adapter, surface, layeringPolicy, nodeVisualRegistry, connectorVisualRegistry,
                selectionRectangle, renderFailureHandler);
        this.viewportVirtualizationSupport = new CanvasViewportVirtualizationSupport(adapter, interactionCapabilities, surface, renderCoordinator::refreshViewportOnly);
        CanvasSelectionOverlayConfigurer.configure(selectionRectangle);
        CanvasDragAutoScroller.install(surface);
        installKeyboardShortcuts();
        installGlobalConnectorMoveGesture();
        installConnectorEditingGestures();
        installBackgroundSelection();
        refresh();
    }
    public Parent root() { return surface.root(); }
    public ZoomableDiagramSurface surface() { return surface; }
    public DiagramInteractionProfile interactionProfile() { return interactionProfile; }
    public boolean endpointDraggingEnabled() { return endpointDraggingEnabled; }
    public CanvasRenderMetricsSnapshot renderMetrics() { return renderCoordinator.metrics(); }
    public void onRenderMetricsChanged(Consumer<CanvasRenderMetricsSnapshot> listener) {
        renderMetricsListener = listener == null ? ignored -> { } : listener;
    }
    public Bounds semanticContentBounds() { return viewportVirtualizationSupport.semanticContentBounds(); }
    public void clear() {
        renderSequence++;
        selectionRectangle.setVisible(false);
        surface.clearContent();
        surface.resetView();
    }
    public void refresh() { refreshInternal(false); }
    public void refreshPreservingViewport() { refreshInternal(true); }
    public boolean deleteSelectedBendPoint() {
        if (!interactionProfile.supportsBendPoints()
                || !adapter.supportsBendPoints()
                || adapter.selection().selectedBendPoint().isEmpty()) {
            return false;
        }
        bendPointController.removeSelected();
        refreshPreservingViewport();
        surface.root().requestFocus();
        return true;
    }
    private void refreshInternal(boolean preserveViewport) {
        renderCoordinator.refresh(preserveViewport);
    }
    CanvasBounds visibleCanvasBounds() { return viewportVirtualizationSupport.visibleCanvasBounds(); }
    void publishRenderMetrics(CanvasRenderMetricsSnapshot snapshot) {
        renderMetricsListener.accept(snapshot == null ? CanvasRenderMetricsSnapshot.empty() : snapshot);
    }
    long nextRenderSequence() { return ++renderSequence; }
    long currentRenderSequence() { return renderSequence; }
    void acceptCurrentModel(InteractiveCanvasModel model) { currentModel = model; }
    void configureConnectorLayerHitTestingForRender() { configureConnectorLayerHitTesting(); }
    void beginConnectorLabelRenderPass(InteractiveCanvasModel model) { connectorLabelOverlayRenderer.beginRenderPass(model); }
    void addRenderedConnectorForRender(InteractiveCanvasConnector connector, InteractiveCanvasModel model,
                                       List<Node> connectorNodes, List<Node> overlays) {
        addRenderedConnector(connector, model, connectorNodes, overlays);
    }
    Node renderNodeForRender(InteractiveCanvasNode node, NodeLayout layout, InteractiveCanvasModel model) {
        return renderNode(node, layout, model);
    }
    List<Node> renderResizeHandlesForRender(InteractiveCanvasModel model) { return renderResizeHandles(model); }
    private void addRenderedConnector(
            InteractiveCanvasConnector connector,
            InteractiveCanvasModel model,
            List<Node> connectorNodes,
            List<Node> overlays
    ) {
        connectorNodes.add(renderConnector(connector, model));
        if (surface.zoomFactor() < 0.70) {
            return;
        }
        Node moveOverlay = renderConnectorMoveOverlay(connector, model);
        if (moveOverlay != null) {
            overlays.add(moveOverlay);
        }
        Node label = renderConnectorLabel(connector, model);
        if (label != null) {
            connectorNodes.add(label);
        }
        overlays.addAll(renderBendPointHandles(connector, model));
    }
    private Node renderConnector(InteractiveCanvasConnector connector, InteractiveCanvasModel model) {
        if (surface.zoomFactor() < 0.55) {
            return CanvasInteractionTargetMetadata.mark(CanvasOverviewConnectorRenderer.render(connector, model, drawingFacade), CanvasInteractionTargetKind.CONNECTOR);
        }
        Node rendered = renderKit.renderConnector(
                connector,
                adapter,
                model.selection().isConnectorSelected(connector.id()),
                drawingFacade
        );
        CanvasInteractionTargetMetadata.mark(rendered, CanvasInteractionTargetKind.CONNECTOR);
        explicitStyleFor(connector.id()).ifPresent(style -> CanvasStyleApplier.applyConnectorStyle(rendered, style));
        if (adapter instanceof CanvasEmphasisPort emphasisPort) rendered.setOpacity(emphasisPort.opacityForConnector(connector.id()));
        if (model.selection().isConnectorSelected(connector.id())) {
            CanvasConnectorSelectionVisualSupport.apply(rendered);
        }
        connectorVisualRegistry.register(connector, rendered);
        if (!connectorLineHitTestingEnabled()) {
            rendered.setMouseTransparent(true);
            return rendered;
        }
        rendered.setOnMousePressed(event -> {
            if (event.getButton() == MouseButton.PRIMARY
                    && event.getClickCount() >= 2
                    && interactionProfile.supportsBendPoints()
                    && adapter.supportsBendPoints()) {
                Point2D canvasPoint = canvasPoint(event.getSceneX(), event.getSceneY());
                bendPointController.add(connector.id(), canvasPoint.getX(), canvasPoint.getY());
                refreshPreservingViewport();
                event.consume();
                return;
            }
            if (event.getButton() == MouseButton.PRIMARY && interactionProfile.supportsConnectorSelection()) {
                adapter.selectConnector(connector.id(), event.isShiftDown());
                connectorDragAnchor = canvasPoint(event.getSceneX(), event.getSceneY());
                connectorDragId = connector.id();
                boolean movableConnector = adapter instanceof CanvasConnectorMovePort movePort
                        && movePort.supportsConnectorMove(connector.id());
                if (!movableConnector) {
                    refreshPreservingViewport();
                }
                event.consume();
            }
        });
        rendered.setOnMouseDragged(event -> {
            if (!event.isPrimaryButtonDown()
                    || !(adapter instanceof CanvasConnectorMovePort movePort)
                    || !movePort.supportsConnectorMove(connector.id())
                    || connectorDragAnchor == null) {
                return;
            }
            Point2D canvasPoint = canvasPoint(event.getSceneX(), event.getSceneY());
            double deltaX = canvasPoint.getX() - connectorDragAnchor.getX();
            double deltaY = canvasPoint.getY() - connectorDragAnchor.getY();
            movePort.moveConnectorBy(connector.id(), deltaX, deltaY);
            rendered.setTranslateY(rendered.getTranslateY() + deltaY);
            translateOverlayNodesForConnector(connector.id(), deltaY);
            connectorDragAnchor = canvasPoint;
            event.consume();
        });
        rendered.setOnMouseReleased(event -> {
            if (connectorDragAnchor != null) {
                connectorDragAnchor = null;
                connectorDragId = null;
                refreshPreservingViewport();
                event.consume();
            }
        });
        return rendered;
    }
    private Node renderConnectorMoveOverlay(InteractiveCanvasConnector connector, InteractiveCanvasModel model) {
        if (!(adapter instanceof CanvasConnectorMovePort movePort)
                || !movePort.supportsConnectorMove(connector.id())
                || !(adapter instanceof CanvasConnectorHitTestPort hitTestPort)) {
            return null;
        }
        java.util.List<Point2D> route = hitTestPort.connectorHitTestRoute(connector, model, drawingFacade).orElse(java.util.List.of());
        if (route.size() < 2) {
            return null;
        }
        /* UML Secuencia necesita una zona de agarre REAL por fila temporal.
         * Las líneas visibles viven en connectorLayer, pero las lifelines y los
         * fragmentos pueden quedar encima y robar el click. Un Polyline grueso
         * transparente tampoco es fiable en todos los skins/event targets de
         * JavaFX. Por eso se usa un Rectangle de overlay por mensaje: es invisible,
         * está en la capa superior y captura el drag aunque el usuario haga click
         * ligeramente arriba/abajo de la flecha o sobre su etiqueta.
         */
        double minX = route.stream().mapToDouble(Point2D::getX).min().orElse(0.0);
        double maxX = route.stream().mapToDouble(Point2D::getX).max().orElse(minX);
        double minY = route.stream().mapToDouble(Point2D::getY).min().orElse(0.0);
        double maxY = route.stream().mapToDouble(Point2D::getY).max().orElse(minY);
        Rectangle rail = new Rectangle(
                Math.max(0.0, minX - 36.0),
                Math.max(0.0, minY - 24.0),
                Math.max(72.0, maxX - minX + 72.0),
                Math.max(48.0, maxY - minY + 48.0));
        rail.getStyleClass().addAll("interactive-canvas-connector-move-rail", "sequence-message-move-rail");
        rail.setFill(Color.color(0.0, 0.0, 0.0, 0.01));
        rail.setStroke(Color.TRANSPARENT);
        rail.setManaged(false);
        rail.setMouseTransparent(false);
        rail.setPickOnBounds(true);
        rail.setUserData(connector.id());
        rail.setOnMousePressed(event -> {
            if (event.getButton() != MouseButton.PRIMARY) {
                return;
            }
            adapter.selectConnector(connector.id(), event.isShiftDown());
            connectorDragAnchor = canvasPoint(event.getSceneX(), event.getSceneY());
            connectorDragId = connector.id();
            surface.root().requestFocus();
            // No refrescar aquí: reconstruir el canvas en MOUSE_PRESSED destruye
            // el Rectangle invisible que acaba de recibir el gesto, por lo que
            // JavaFX ya no entrega los MOUSE_DRAGGED siguientes al rail. La
            // selección se consolida en release; durante el drag se mueve la
            // flecha viva y su etiqueta como una unidad.
            event.consume();
        });
        rail.setOnMouseDragged(event -> {
            if (!event.isPrimaryButtonDown() || connectorDragAnchor == null) {
                return;
            }
            Point2D canvasPoint = canvasPoint(event.getSceneX(), event.getSceneY());
            double deltaX = canvasPoint.getX() - connectorDragAnchor.getX();
            double deltaY = canvasPoint.getY() - connectorDragAnchor.getY();
            applyLiveConnectorMove(connector.id(), movePort, deltaX, deltaY);
            connectorDragAnchor = canvasPoint;
            event.consume();
        });
        rail.setOnMouseReleased(event -> {
            if (connectorDragAnchor == null) {
                return;
            }
            connectorDragAnchor = null;
            connectorDragId = null;
            finishConnectorMoveGesture();
            event.consume();
        });
        return rail;
    }
    private void applyLiveConnectorMove(String connectorId, CanvasConnectorMovePort movePort, double deltaX, double deltaY) {
        if (Math.abs(deltaX) < 0.001 && Math.abs(deltaY) < 0.001) {
            return;
        }
        // Los mensajes UML Secuencia solo se corrigen verticalmente: se conserva
        // el orden semántico y se desplaza la fila visual completa.
        movePort.moveConnectorBy(connectorId, 0.0, deltaY);
        connectorVisualRegistry.translateVisualBy(connectorId, 0.0, deltaY);
        translateOverlayNodesForConnector(connectorId, deltaY);
    }
    private void finishConnectorMoveGesture() {
        refreshPreservingViewport();
    }
    private void translateOverlayNodesForConnector(String connectorId, double deltaY) {
        if (connectorId == null || Math.abs(deltaY) < 0.001) {
            return;
        }
        translateOverlayNodesForConnector(surface.layers().overlayLayer(), connectorId, deltaY);
    }
    private void translateOverlayNodesForConnector(Node node, String connectorId, double deltaY) {
        if (node == null) {
            return;
        }
        Object data = node.getUserData();
        if (connectorId.equals(data)) {
            node.setTranslateY(node.getTranslateY() + deltaY);
        }
        if (node instanceof Parent parent) {
            for (Node child : parent.getChildrenUnmodifiable()) {
                translateOverlayNodesForConnector(child, connectorId, deltaY);
            }
        }
    }
    private void installGlobalConnectorMoveGesture() {
        CanvasGlobalConnectorMoveGestureInstaller.install(surface, adapter, interactionCapabilities, drawingFacade, this::canvasPoint, () -> currentModel,
                this::applyLiveConnectorMove, this::refreshPreservingViewport);
    }
    private boolean connectorLineHitTestingEnabled() { return interactionCapabilities.connectorPickMode() == CanvasInteractionCapabilities.ConnectorPickMode.DIRECT_LINE; }
    private void configureConnectorLayerHitTesting() { surface.layers().connectorLayer().setMouseTransparent(!connectorLineHitTestingEnabled()); }
    private Node renderConnectorLabel(InteractiveCanvasConnector connector, InteractiveCanvasModel model) { return connectorLabelOverlayRenderer.renderLabel(connector, model); }
    private List<Node> renderBendPointHandles(InteractiveCanvasConnector connector, InteractiveCanvasModel model) { return bendPointHandleRenderer.renderBendPointHandles(connector, model); }
    private List<Node> renderResizeHandles(InteractiveCanvasModel model) { return resizeHandleLayer.renderHandles(model); }
    private Node renderNode(InteractiveCanvasNode node, NodeLayout layout, InteractiveCanvasModel model) {
        Node rendered = renderKit.renderNode(node, CanvasBounds.from(layout),
                CanvasSelectionProjection.isNodeSelectedOrEndpointOfSelectedConnector(model, node.id()), drawingFacade);
        nodeVisualRegistry.register(node.id(), rendered);
        explicitStyleFor(node.id()).ifPresent(style -> CanvasStyleApplier.applyNodeStyle(rendered, style));
        if (adapter instanceof CanvasEmphasisPort emphasisPort) {
            rendered.setOpacity(emphasisPort.opacityForNode(node.id()));
            CanvasNodeEmphasis emphasis = emphasisPort.emphasisForNode(node.id());
            if (emphasis != null && !emphasis.styleClass().isBlank()) rendered.getStyleClass().add(emphasis.styleClass());
        }
        nodeInteractionCoordinator.install(node, rendered);
        return rendered;
    }
    private java.util.Optional<ElementStyle> explicitStyleFor(String elementId) {
        return adapter instanceof CanvasStylePort stylePort
                ? stylePort.explicitStyleForElement(elementId)
                : java.util.Optional.empty();
    }
    private void installKeyboardShortcuts() {
        CanvasKeyboardShortcutInstaller.install(
                surface.root(), adapter, interactionProfile, bendPointController, this::refreshPreservingViewport);
    }
    private void installConnectorEditingGestures() {
        CanvasConnectorGestureInstaller.install(
                surface,
                adapter,
                interactionProfile,
                interactionCapabilities,
                this::canvasPoint,
                () -> currentModel,
                drawingFacade,
                this::refreshPreservingViewport
        );
    }
    private void installBackgroundSelection() {
        CanvasBackgroundGestureInstaller.install(
                surface,
                adapter,
                interactionProfile,
                areaSelectionController,
                selectionRectangle,
                this::canvasPoint,
                this::refreshPreservingViewport
        );
    }
    private Point2D canvasPoint(double sceneX, double sceneY) {
        Point2D workspacePoint = surface.coordinates().sceneToWorkspace(sceneX, sceneY);
        return new Point2D(
                workspacePoint.getX() - surface.config().contentOriginX(),
                workspacePoint.getY() - surface.config().contentOriginY()
        );
    }
}
