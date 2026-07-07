package com.marcosmoreira.domainmodelstudio.presentation.interactivecanvas;

import java.util.List;
import java.util.Set;

/** Resultado inmutable de decidir qué parte del modelo completo se materializa ahora. */
public record CanvasVirtualizationPlan(
        List<InteractiveCanvasNode> nodes,
        List<InteractiveCanvasConnector> connectors,
        Set<String> materializedNodeIds,
        Set<String> materializedConnectorIds,
        CanvasBounds viewportBounds,
        CanvasBounds preloadBounds,
        CanvasVirtualizationLevelOfDetail levelOfDetail,
        int totalNodeCount,
        int totalConnectorCount
) {
    public CanvasVirtualizationPlan {
        nodes = List.copyOf(nodes == null ? List.of() : nodes);
        connectors = List.copyOf(connectors == null ? List.of() : connectors);
        materializedNodeIds = Set.copyOf(materializedNodeIds == null ? Set.of() : materializedNodeIds);
        materializedConnectorIds = Set.copyOf(materializedConnectorIds == null ? Set.of() : materializedConnectorIds);
        levelOfDetail = levelOfDetail == null ? CanvasVirtualizationLevelOfDetail.BALANCED : levelOfDetail;
        totalNodeCount = Math.max(0, totalNodeCount);
        totalConnectorCount = Math.max(0, totalConnectorCount);
    }

    public int culledNodeCount() {
        return Math.max(0, totalNodeCount - nodes.size());
    }

    public int culledConnectorCount() {
        return Math.max(0, totalConnectorCount - connectors.size());
    }

    public boolean sameMaterialization(CanvasVirtualizationPlan other) {
        return other != null
                && materializedNodeIds.equals(other.materializedNodeIds)
                && materializedConnectorIds.equals(other.materializedConnectorIds)
                && levelOfDetail == other.levelOfDetail;
    }
}
