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
        stopProgressiveRender();
        List<InteractiveCanvasConnector> connectors = List.of();
        List<InteractiveCanvasNode> nodes = List.of();
        try {
            InteractiveCanvasModel fullModel = InteractiveCanvasModel.from(adapter);
            latestFullModel = fullModel;
            owner.acceptCurrentModel(fullModel);
            nodePool.retainKnownIds(nodeIds(fullModel.visibleNodes()));
            CanvasVirtualizationPlan plan = planFor(fullModel);
            latestPlan = plan;
            InteractiveCanvasModel materializedModel = fullModel.materializedView(plan.nodes(), plan.connectors());
            connectors = plan.connectors();
            nodes = layeringPolicy.orderNodes(plan.nodes(), materializedModel);
            surface.ensureWorkspaceContains(owner.semanticContentBounds());
            renderProjection(sequence, materializedModel, connectors, nodes, plan, preserveViewport);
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
        try {
            CanvasVirtualizationPlan nextPlan = planFor(fullModel);
            if (nextPlan.sameMaterialization(latestPlan)) {
                return;
            }
            long sequence = owner.nextRenderSequence();
            stopProgressiveRender();
            latestPlan = nextPlan;
            InteractiveCanvasModel materializedModel = fullModel.materializedView(nextPlan.nodes(), nextPlan.connectors());
            List<InteractiveCanvasNode> nodes = layeringPolicy.orderNodes(nextPlan.nodes(), materializedModel);
            renderProjection(sequence, materializedModel, nextPlan.connectors(), nodes, nextPlan, true);
        } catch (OutOfMemoryError error) {
            handleFailure("actualizar viewport virtualizado", 0, 0, error);
        } catch (RuntimeException exception) {
            handleFailure("actualizar viewport virtualizado", 0, 0, exception);
        }
    }

    CanvasRenderMetricsSnapshot metrics() {
        return metricsTracker.snapshot();
    }

    private CanvasVirtualizationPlan planFor(InteractiveCanvasModel fullModel) {
        CanvasVirtualizationSettings settings = adapter instanceof CanvasVirtualizationPort port
                ? port.virtualizationSettings()
                : disabledVirtualizationSettings();
        return virtualizationPlanner.plan(
                fullModel,
                owner.visibleCanvasBounds(),
                surface.zoomFactor(),
                settings);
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
        boolean progressive = BATCH_POLICY.requiresBatchedRender(connectors.size(), nodes.size())
                || plan.culledNodeCount() > 0
                || plan.culledConnectorCount() > 0;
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
        for (InteractiveCanvasConnector connector : connectors) {
            owner.addRenderedConnectorForRender(connector, model, connectorNodes, overlays);
        }
        overlays.addAll(owner.renderResizeHandlesForRender(model));
        surface.setLayeredContent(backgroundNodes, connectorNodes, foregroundNodes, overlays);
        metricsTracker.recordPulse(System.nanoTime() - started, connectors.size() + nodes.size(), reused);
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
            surface.layers().backgroundNodeLayer().getChildren().clear();
            surface.layers().connectorLayer().getChildren().clear();
            surface.layers().nodeLayer().getChildren().clear();
            surface.layers().overlayLayer().getChildren().setAll(selectionRectangle);
            surface.layers().livePreviewLayer().getChildren().clear();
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
        int processed = 0;
        int reused = 0;
        try {
            // Primero tarjetas cercanas al viewport: el usuario obtiene contenido útil antes que líneas.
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
                    processed++;
                }
                surface.layers().backgroundNodeLayer().getChildren().addAll(background);
                surface.layers().nodeLayer().getChildren().addAll(foreground);
            } else {
                List<InteractiveCanvasConnector> pulseConnectors =
                        session.queue.drainConnectors(BATCH_POLICY.connectorBatchSize());
                if (!pulseConnectors.isEmpty()) {
                    List<Node> connectorNodes = new ArrayList<>();
                    List<Node> overlays = new ArrayList<>();
                    for (InteractiveCanvasConnector connector : pulseConnectors) {
                        owner.addRenderedConnectorForRender(connector, session.model, connectorNodes, overlays);
                        processed++;
                    }
                    surface.layers().connectorLayer().getChildren().addAll(connectorNodes);
                    surface.layers().overlayLayer().getChildren().addAll(overlays);
                }
            }

            metricsTracker.recordPulse(System.nanoTime() - started, processed, reused);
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
        return semanticFingerprint + '|'
                + Double.doubleToLongBits(layout.x()) + ','
                + Double.doubleToLongBits(layout.y()) + ','
                + Double.doubleToLongBits(layout.width()) + ','
                + Double.doubleToLongBits(layout.height()) + ','
                + layout.visible() + '|'
                + model.selection().isNodeSelected(node.id()) + '|'
                + model.selection().selectedConnectorIds() + '|'
                + style;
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

    private static CanvasVirtualizationSettings disabledVirtualizationSettings() {
        return new CanvasVirtualizationSettings(
                Integer.MAX_VALUE,
                0.0,
                0.34,
                0.86,
                Integer.MAX_VALUE,
                Integer.MAX_VALUE,
                Integer.MAX_VALUE,
                Integer.MAX_VALUE,
                Integer.MAX_VALUE,
                Integer.MAX_VALUE);
    }

    private static final class ProgressiveSession {
        private final long sequence;
        private final InteractiveCanvasModel model;
        private final CanvasProgressiveRenderQueue queue;
        private final int connectorCount;
        private final int nodeCount;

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
