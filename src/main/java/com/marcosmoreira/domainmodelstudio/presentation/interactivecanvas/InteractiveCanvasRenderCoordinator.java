package com.marcosmoreira.domainmodelstudio.presentation.interactivecanvas;

import com.marcosmoreira.domainmodelstudio.domain.layout.NodeLayout;
import com.marcosmoreira.domainmodelstudio.presentation.diagramcanvas.ZoomableDiagramSurface;
import java.util.ArrayList;
import java.util.LinkedHashSet;
import java.util.List;
import java.util.Objects;
import java.util.Set;
import javafx.animation.AnimationTimer;
import javafx.scene.Node;
import javafx.scene.shape.Rectangle;

/**
 * Coordina render síncrono, progresivo y virtualizado sin perder el snapshot completo.
 *
 * <p>La 075 separa dos operaciones: reconstruir el modelo cuando cambia el diagrama y
 * cambiar únicamente la ventana materializada cuando el usuario hace pan/zoom. La segunda
 * ruta reutiliza el snapshot y el pool de nodos JavaFX.</p>
 */
final class InteractiveCanvasRenderCoordinator {
    private static final InteractiveCanvasRenderBatchPolicy BATCH_POLICY = InteractiveCanvasRenderBatchPolicy.defaults();
    private static final int NODE_POOL_LIMIT = 420;

    private final InteractiveCanvasSurfaceView owner;
    private final InteractiveCanvasAdapter adapter;
    private final ZoomableDiagramSurface surface;
    private final CanvasLayeringPolicy layeringPolicy;
    private final CanvasNodeVisualRegistry nodeVisualRegistry;
    private final CanvasConnectorVisualRegistry connectorVisualRegistry;
    private final Rectangle selectionRectangle;
    private final CanvasRenderFailureHandler renderFailureHandler;
    private final CanvasViewportVirtualizationPlanner virtualizationPlanner = new CanvasViewportVirtualizationPlanner();
    private final CanvasBackgroundRenderPlanner backgroundPlanner = new CanvasBackgroundRenderPlanner(virtualizationPlanner);
    private final CanvasMaterializedNodePool nodePool = new CanvasMaterializedNodePool(NODE_POOL_LIMIT);
    private final CanvasRenderMetricsTracker metricsTracker = new CanvasRenderMetricsTracker();
    private final AnimationTimer progressiveTimer;

    private InteractiveCanvasModel latestFullModel;
    private CanvasVirtualizationPlan latestPlan;
    private ProgressiveSession progressiveSession;

    InteractiveCanvasRenderCoordinator(
            InteractiveCanvasSurfaceView owner,
            InteractiveCanvasAdapter adapter,
            ZoomableDiagramSurface surface,
            CanvasLayeringPolicy layeringPolicy,
            CanvasNodeVisualRegistry nodeVisualRegistry,
            CanvasConnectorVisualRegistry connectorVisualRegistry,
            Rectangle selectionRectangle,
            CanvasRenderFailureHandler renderFailureHandler
    ) {
        this.owner = Objects.requireNonNull(owner, "owner");
        this.adapter = Objects.requireNonNull(adapter, "adapter");
        this.surface = Objects.requireNonNull(surface, "surface");
        this.layeringPolicy = Objects.requireNonNull(layeringPolicy, "layeringPolicy");
        this.nodeVisualRegistry = Objects.requireNonNull(nodeVisualRegistry, "nodeVisualRegistry");
        this.connectorVisualRegistry = Objects.requireNonNull(connectorVisualRegistry, "connectorVisualRegistry");
        this.selectionRectangle = Objects.requireNonNull(selectionRectangle, "selectionRectangle");
        this.renderFailureHandler = Objects.requireNonNull(renderFailureHandler, "renderFailureHandler");
        this.progressiveTimer = new AnimationTimer() {
            @Override public void handle(long now) {
                processProgressivePulse();
            }
        };
    }

    void refresh(boolean preserveViewport) {
        long sequence = owner.nextRenderSequence();
        List<InteractiveCanvasConnector> connectors = List.of();
        List<InteractiveCanvasNode> nodes = List.of();
        try {
            InteractiveCanvasModel fullModel = InteractiveCanvasModel.from(adapter);
            latestFullModel = fullModel;
            owner.acceptCurrentModel(fullModel);
            nodePool.retainKnownIds(nodeIds(fullModel.visibleNodes()));
            owner.publishRenderMetrics(CanvasRenderMetricsSnapshot.planning(
                    fullModel.visibleNodes().size(), fullModel.visibleConnectors().size()));
            submitPlan(sequence, fullModel, preserveViewport, false);
        } catch (OutOfMemoryError error) {
            handleFailure("preparar/renderizar", connectors.size(), nodes.size(), error);
        } catch (RuntimeException exception) {
            handleFailure("preparar/renderizar", connectors.size(), nodes.size(), exception);
        }
    }

    /** Recalcula solo qué elementos están vivos; no vuelve a consultar el ViewModel. */
    void refreshViewportOnly() {
        InteractiveCanvasModel fullModel = latestFullModel;
        if (fullModel == null) {
            return;
        }
        long sequence = owner.nextRenderSequence();
        owner.publishRenderMetrics(CanvasRenderMetricsSnapshot.planning(
                fullModel.visibleNodes().size(), fullModel.visibleConnectors().size()));
        // El viewport ya está en la posición pedida por el usuario. Restaurar seis
        // veces un ancla anterior después del zoom producía el pequeño desfase visible.
        submitPlan(sequence, fullModel, false, true);
    }

    CanvasRenderMetricsSnapshot metrics() {
        return metricsTracker.snapshot();
    }

    private void submitPlan(long sequence, InteractiveCanvasModel fullModel,
                            boolean preserveViewport, boolean skipEquivalentMaterialization) {
        CanvasVirtualizationSettings settings = adapter instanceof CanvasVirtualizationPort port
                ? port.virtualizationSettings()
                : CanvasVirtualizationSettings.specializedCanvasDefaults();
        backgroundPlanner.submit(sequence, fullModel,
                owner.visibleCanvasBounds(),
                surface.zoomFactor(),
                settings,
                planned -> applyPlannedGeneration(planned, preserveViewport, skipEquivalentMaterialization),
                throwable -> {
                    if (sequence == owner.currentRenderSequence())
                        handleFailure("planificar viewport", 0, 0, throwable);
                });
    }

    private void applyPlannedGeneration(
            CanvasBackgroundRenderPlanner.PlannedGeneration planned,
            boolean preserveViewport,
            boolean skipEquivalentMaterialization
    ) {
        if (planned.generation() != owner.currentRenderSequence()) return;
        CanvasVirtualizationPlan plan = planned.plan();
        if (skipEquivalentMaterialization && plan.sameMaterialization(latestPlan)
                && metricsTracker.snapshot().complete()) {
            // Un pan/zoom que no cambia la ventana materializada no necesita reconstruir
            // nodos. Si el render anterior seguía en curso, en cambio, esta generación
            // debe retomarlo porque el contador de secuencia ya invalidó su sesión.
            owner.publishRenderMetrics(metricsTracker.snapshot());
            return;
        }
        stopProgressiveRender();
        latestPlan = plan;
        InteractiveCanvasModel materializedModel = planned.model().materializedView(plan.nodes(), plan.connectors());
        List<InteractiveCanvasNode> nodes = layeringPolicy.orderNodes(plan.nodes(), materializedModel);
        surface.ensureWorkspaceContains(owner.semanticContentBounds());
        renderProjection(planned.generation(), materializedModel, plan.connectors(), nodes, plan, preserveViewport);
    }

    private void renderProjection(
            long sequence,
            InteractiveCanvasModel model,
            List<InteractiveCanvasConnector> connectors,
            List<InteractiveCanvasNode> nodes,
            CanvasVirtualizationPlan plan,
            boolean preserveViewport
    ) {
        metricsTracker.beginPlan(plan, connectors.size() + nodes.size());
        // Virtualizar el modelo completo no vuelve grande la proyección visible.
        // Solo se reparte en pulsos cuando lo que realmente se materializará supera
        // el presupuesto; así diagramas medianos no muestran una construcción por capas.
        boolean progressive = BATCH_POLICY.requiresBatchedRender(connectors.size(), nodes.size());
        if (progressive) {
            startProgressiveRender(sequence, model, connectors, nodes);
            return;
        }
        if (preserveViewport) {
            surface.preservingViewport(() -> renderSynchronously(model, connectors, nodes));
        } else {
            renderSynchronously(model, connectors, nodes);
        }
    }

    private void renderSynchronously(
            InteractiveCanvasModel model,
            List<InteractiveCanvasConnector> connectors,
            List<InteractiveCanvasNode> nodes
    ) {
        long started = System.nanoTime();
        nodeVisualRegistry.clear();
        connectorVisualRegistry.clear();
        owner.configureConnectorLayerHitTestingForRender();
        owner.beginConnectorLabelRenderPass(model);
        List<Node> connectorNodes = new ArrayList<>();
        List<Node> overlays = new ArrayList<>();
        overlays.add(selectionRectangle);
        int reused = 0;
        List<Node> backgroundNodes = new ArrayList<>();
        List<Node> foregroundNodes = new ArrayList<>();
        for (InteractiveCanvasNode node : nodes) {
            NodeLayout layout = model.layoutForNode(node.id()).orElse(null);
            if (layout == null) continue;
            CanvasMaterializedNodePool.Acquisition acquisition = acquireNode(node, layout, model);
            if (acquisition.reused()) reused++;
            addByLayer(node, acquisition.node(), backgroundNodes, foregroundNodes);
        }
        if (surface.zoomFactor() < 0.55) {
            connectorNodes.addAll(CanvasOverviewConnectorTileRenderer.render(
                    connectors, model, owner.visibleCanvasBounds(), virtualizationPlanner.routeCache(),
                    surface.zoomFactor(), adapter instanceof CanvasEmphasisPort port ? port : null));
        } else {
            for (InteractiveCanvasConnector connector : connectors) {
                owner.addRenderedConnectorForRender(connector, model, connectorNodes, overlays);
            }
        }
        overlays.addAll(owner.renderResizeHandlesForRender(model));
        surface.setLayeredContent(backgroundNodes, connectorNodes, foregroundNodes, overlays);
        metricsTracker.recordPulse(System.nanoTime() - started, nodes.size(), connectors.size(), reused);
        owner.publishRenderMetrics(metricsTracker.snapshot());
    }

    private void startProgressiveRender(
            long sequence,
            InteractiveCanvasModel model,
            List<InteractiveCanvasConnector> connectors,
            List<InteractiveCanvasNode> nodes
    ) {
        try {
            nodeVisualRegistry.clear();
            connectorVisualRegistry.clear();
            owner.configureConnectorLayerHitTestingForRender();
            owner.beginConnectorLabelRenderPass(model);
            progressiveSession = new ProgressiveSession(sequence, model, connectors, nodes);
            progressiveTimer.start();
        } catch (OutOfMemoryError error) {
            handleFailure("iniciar render progresivo", connectors.size(), nodes.size(), error);
        } catch (RuntimeException exception) {
            handleFailure("iniciar render progresivo", connectors.size(), nodes.size(), exception);
        }
    }

    private void processProgressivePulse() {
        ProgressiveSession session = progressiveSession;
        if (session == null) {
            progressiveTimer.stop();
            return;
        }
        if (session.sequence != owner.currentRenderSequence()) {
            stopProgressiveRender();
            return;
        }
        long started = System.nanoTime();
        int processedNodes = 0;
        int processedConnectors = 0;
        int reused = 0;
        try {
            if (!session.committed) {
                surface.layers().backgroundNodeLayer().getChildren().clear();
                surface.layers().connectorLayer().getChildren().clear();
                surface.layers().nodeLayer().getChildren().clear();
                surface.layers().overlayLayer().getChildren().setAll(selectionRectangle);
                surface.layers().livePreviewLayer().getChildren().clear();
                session.committed = true;
            }
            // Las tarjetas conservan prioridad, pero cada pulso intercala algunas relaciones:
            // así las flechas no esperan a que termine por completo una vista grande.
            boolean nodePulse = session.queue.hasNodes();
            if (session.queue.hasNodes()) {
                List<Node> background = new ArrayList<>();
                List<Node> foreground = new ArrayList<>();
                List<InteractiveCanvasNode> pulseNodes = session.queue.drainNodes(BATCH_POLICY.nodeBatchSize());
                for (InteractiveCanvasNode node : pulseNodes) {
                    NodeLayout layout = session.model.layoutForNode(node.id()).orElse(null);
                    if (layout == null) continue;
                    CanvasMaterializedNodePool.Acquisition acquisition = acquireNode(node, layout, session.model);
                    if (acquisition.reused()) reused++;
                    addByLayer(node, acquisition.node(), background, foreground);
                    processedNodes++;
                }
                surface.layers().backgroundNodeLayer().getChildren().addAll(background);
                surface.layers().nodeLayer().getChildren().addAll(foreground);
            }
            int connectorBudget = nodePulse
                    ? Math.max(1, BATCH_POLICY.connectorBatchSize() / 3)
                    : BATCH_POLICY.connectorBatchSize();
            boolean overviewTiles = surface.zoomFactor() < 0.55;
            List<InteractiveCanvasConnector> pulseConnectors = session.queue.drainConnectors(
                    overviewTiles ? Integer.MAX_VALUE : connectorBudget);
            if (!pulseConnectors.isEmpty()) {
                List<Node> connectorNodes = new ArrayList<>();
                List<Node> overlays = new ArrayList<>();
                if (overviewTiles) {
                    connectorNodes.addAll(CanvasOverviewConnectorTileRenderer.render(
                            pulseConnectors, session.model, owner.visibleCanvasBounds(), virtualizationPlanner.routeCache(),
                            surface.zoomFactor(), adapter instanceof CanvasEmphasisPort port ? port : null));
                    processedConnectors += pulseConnectors.size();
                } else {
                    for (InteractiveCanvasConnector connector : pulseConnectors) {
                        owner.addRenderedConnectorForRender(connector, session.model, connectorNodes, overlays);
                        processedConnectors++;
                    }
                }
                surface.layers().connectorLayer().getChildren().addAll(connectorNodes);
                surface.layers().overlayLayer().getChildren().addAll(overlays);
            }

            metricsTracker.recordPulse(System.nanoTime() - started, processedNodes, processedConnectors, reused);
            owner.publishRenderMetrics(metricsTracker.snapshot());
            if (session.finished()) {
                finishProgressiveRender(session);
            }
        } catch (OutOfMemoryError error) {
            handleFailure("renderizar pulso progresivo", session.connectorCount, session.nodeCount, error);
        } catch (RuntimeException exception) {
            handleFailure("renderizar pulso progresivo", session.connectorCount, session.nodeCount, exception);
        }
    }

    private void finishProgressiveRender(ProgressiveSession session) {
        if (session.sequence != owner.currentRenderSequence()) {
            stopProgressiveRender();
            return;
        }
        surface.layers().overlayLayer().getChildren().addAll(owner.renderResizeHandlesForRender(session.model));
        surface.ensureWorkspaceContains(owner.semanticContentBounds());
        progressiveSession = null;
        progressiveTimer.stop();
        owner.publishRenderMetrics(metricsTracker.snapshot());
    }

    private CanvasMaterializedNodePool.Acquisition acquireNode(
            InteractiveCanvasNode node,
            NodeLayout layout,
            InteractiveCanvasModel model
    ) {
        String fingerprint = nodeFingerprint(node, layout, model);
        CanvasMaterializedNodePool.Acquisition acquisition = nodePool.acquire(
                node.id(),
                fingerprint,
                () -> owner.renderNodeForRender(node, layout, model));
        if (acquisition.reused()) {
            nodeVisualRegistry.register(node.id(), acquisition.node());
        }
        return acquisition;
    }

    private String nodeFingerprint(InteractiveCanvasNode node, NodeLayout layout, InteractiveCanvasModel model) {
        String style = adapter instanceof CanvasStylePort stylePort
                ? stylePort.explicitStyleForElement(node.id()).map(Object::toString).orElse("")
                : "";
        String semanticFingerprint = adapter instanceof CanvasNodeRenderFingerprintPort fingerprintPort
                ? fingerprintPort.renderFingerprintForNode(node.id())
                : node.toString();
        String emphasis = adapter instanceof CanvasEmphasisPort emphasisPort ? emphasisPort.emphasisFingerprint() : "";
        return semanticFingerprint + '|'
                + Double.doubleToLongBits(layout.x()) + ','
                + Double.doubleToLongBits(layout.y()) + ','
                + Double.doubleToLongBits(layout.width()) + ','
                + Double.doubleToLongBits(layout.height()) + ','
                + layout.visible() + '|'
                + model.selection().isNodeSelected(node.id()) + '|'
                + model.selection().selectedConnectorIds() + '|'
                + style + '|' + emphasis;
    }

    private void addByLayer(
            InteractiveCanvasNode node,
            Node rendered,
            List<Node> background,
            List<Node> foreground
    ) {
        if (rendered == null) return;
        if (layeringPolicy.visualLayerFor(node) == CanvasVisualLayer.CONTAINER) {
            background.add(rendered);
        } else {
            foreground.add(rendered);
        }
    }

    private void stopProgressiveRender() {
        progressiveSession = null;
        progressiveTimer.stop();
    }

    private void handleFailure(String phase, int connectorCount, int nodeCount, Throwable throwable) {
        stopProgressiveRender();
        renderFailureHandler.handle(phase, connectorCount, nodeCount, throwable);
    }

    private static Set<String> nodeIds(List<InteractiveCanvasNode> nodes) {
        Set<String> result = new LinkedHashSet<>();
        for (InteractiveCanvasNode node : nodes) {
            result.add(node.id());
        }
        return Set.copyOf(result);
    }

    private static final class ProgressiveSession {
        private final long sequence;
        private final InteractiveCanvasModel model;
        private final CanvasProgressiveRenderQueue queue;
        private final int connectorCount;
        private final int nodeCount;
        private boolean committed;

        private ProgressiveSession(
                long sequence,
                InteractiveCanvasModel model,
                List<InteractiveCanvasConnector> connectors,
                List<InteractiveCanvasNode> nodes
        ) {
            this.sequence = sequence;
            this.model = model;
            this.queue = new CanvasProgressiveRenderQueue(nodes, connectors);
            this.connectorCount = connectors.size();
            this.nodeCount = nodes.size();
        }

        private boolean finished() {
            return queue.empty();
        }
    }
}
