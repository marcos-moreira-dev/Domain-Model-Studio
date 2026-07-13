package com.marcosmoreira.domainmodelstudio.presentation.interactivecanvas;

/** Acumulador pequeño de métricas; no depende de JavaFX y puede probarse aisladamente. */
final class CanvasRenderMetricsTracker {
    private long pulseCount;
    private double lastPulseMillis;
    private double maxPulseMillis;
    private int fullNodeCount;
    private int fullConnectorCount;
    private int materializedNodeCount;
    private int materializedConnectorCount;
    private int processedNodeCount;
    private int processedConnectorCount;
    private int queuedElementCount;
    private int reusedNodeCount;
    private CanvasVirtualizationLevelOfDetail level = CanvasVirtualizationLevelOfDetail.BALANCED;

    void beginPlan(CanvasVirtualizationPlan plan, int queuedElements) {
        if (plan == null) {
            return;
        }
        fullNodeCount = plan.totalNodeCount();
        fullConnectorCount = plan.totalConnectorCount();
        materializedNodeCount = plan.nodes().size();
        materializedConnectorCount = plan.connectors().size();
        queuedElementCount = Math.max(0, queuedElements);
        processedNodeCount = 0;
        processedConnectorCount = 0;
        reusedNodeCount = 0;
        level = plan.levelOfDetail();
    }

    void recordPulse(long elapsedNanos, int processedNodes, int processedConnectors, int reusedNodes) {
        pulseCount++;
        lastPulseMillis = Math.max(0L, elapsedNanos) / 1_000_000.0;
        maxPulseMillis = Math.max(maxPulseMillis, lastPulseMillis);
        processedNodeCount = Math.min(materializedNodeCount,
                processedNodeCount + Math.max(0, processedNodes));
        processedConnectorCount = Math.min(materializedConnectorCount,
                processedConnectorCount + Math.max(0, processedConnectors));
        queuedElementCount = Math.max(0, queuedElementCount
                - Math.max(0, processedNodes) - Math.max(0, processedConnectors));
        reusedNodeCount += Math.max(0, reusedNodes);
    }

    CanvasRenderMetricsSnapshot snapshot() {
        return new CanvasRenderMetricsSnapshot(
                pulseCount,
                lastPulseMillis,
                maxPulseMillis,
                fullNodeCount,
                fullConnectorCount,
                materializedNodeCount,
                materializedConnectorCount,
                processedNodeCount,
                processedConnectorCount,
                queuedElementCount,
                reusedNodeCount,
                level);
    }
}
