package com.marcosmoreira.domainmodelstudio.presentation.interactivecanvas;

/** Métricas observables del render progresivo y virtualizado del canvas. */
public record CanvasRenderMetricsSnapshot(
        long pulseCount,
        double lastPulseMillis,
        double maxPulseMillis,
        int fullNodeCount,
        int fullConnectorCount,
        int materializedNodeCount,
        int materializedConnectorCount,
        int processedNodeCount,
        int processedConnectorCount,
        int queuedElementCount,
        int reusedNodeCount,
        CanvasVirtualizationLevelOfDetail levelOfDetail
) {
    public CanvasRenderMetricsSnapshot {
        pulseCount = Math.max(0L, pulseCount);
        lastPulseMillis = finiteNonNegative(lastPulseMillis);
        maxPulseMillis = finiteNonNegative(maxPulseMillis);
        fullNodeCount = Math.max(0, fullNodeCount);
        fullConnectorCount = Math.max(0, fullConnectorCount);
        materializedNodeCount = Math.max(0, materializedNodeCount);
        materializedConnectorCount = Math.max(0, materializedConnectorCount);
        processedNodeCount = Math.max(0, Math.min(processedNodeCount, materializedNodeCount));
        processedConnectorCount = Math.max(0, Math.min(processedConnectorCount, materializedConnectorCount));
        queuedElementCount = Math.max(0, queuedElementCount);
        reusedNodeCount = Math.max(0, reusedNodeCount);
        levelOfDetail = levelOfDetail == null ? CanvasVirtualizationLevelOfDetail.BALANCED : levelOfDetail;
    }

    public static CanvasRenderMetricsSnapshot empty() {
        return new CanvasRenderMetricsSnapshot(0, 0, 0, 0, 0, 0, 0, 0, 0, 0, 0,
                CanvasVirtualizationLevelOfDetail.BALANCED);
    }

    public static CanvasRenderMetricsSnapshot planning(int nodes, int connectors) {
        int safeNodes = Math.max(0, nodes);
        int safeConnectors = Math.max(0, connectors);
        return new CanvasRenderMetricsSnapshot(0, 0, 0, safeNodes, safeConnectors,
                0, 0, 0, 0, safeNodes + safeConnectors, 0,
                CanvasVirtualizationLevelOfDetail.BALANCED);
    }

    public boolean complete() {
        return queuedElementCount == 0
                && processedNodeCount >= materializedNodeCount
                && processedConnectorCount >= materializedConnectorCount;
    }

    public String compactSummary() {
        return "Render " + materializedNodeCount + "/" + fullNodeCount + " N · "
                + materializedConnectorCount + "/" + fullConnectorCount + " R · "
                + levelOfDetail.name().toLowerCase(java.util.Locale.ROOT) + " · "
                + String.format(java.util.Locale.ROOT, "%.1f ms", lastPulseMillis);
    }

    private static double finiteNonNegative(double value) {
        return Double.isFinite(value) && value >= 0.0 ? value : 0.0;
    }
}
