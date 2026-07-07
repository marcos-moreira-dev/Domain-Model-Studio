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
        reusedNodeCount = 0;
        level = plan.levelOfDetail();
    }

    void recordPulse(long elapsedNanos, int processedElements, int reusedNodes) {
        pulseCount++;
        lastPulseMillis = Math.max(0L, elapsedNanos) / 1_000_000.0;
        maxPulseMillis = Math.max(maxPulseMillis, lastPulseMillis);
        queuedElementCount = Math.max(0, queuedElementCount - Math.max(0, processedElements));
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
                queuedElementCount,
                reusedNodeCount,
                level);
    }
}
