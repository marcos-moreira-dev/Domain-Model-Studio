package com.marcosmoreira.domainmodelstudio.presentation.interactivecanvas;

import static org.junit.jupiter.api.Assertions.*;
import com.marcosmoreira.domainmodelstudio.domain.layout.ConnectorLayout;
import com.marcosmoreira.domainmodelstudio.domain.layout.NodeLayout;
import java.util.*;
import org.junit.jupiter.api.Test;

class LargeSpecializedCanvasRegressionTest {
    @Test void thousandNodeSnapshotStaysCompleteWhileLiveProjectionRemainsBounded() {
        int count = 1_000;
        List<InteractiveCanvasNode> nodes = new ArrayList<>();
        List<InteractiveCanvasConnector> connectors = new ArrayList<>();
        Map<String, NodeLayout> layouts = new LinkedHashMap<>();
        Map<String, ConnectorLayout> routes = new LinkedHashMap<>();
        for (int index = 0; index < count; index++) {
            String id = "n" + index;
            nodes.add(InteractiveCanvasNode.of(id, id, "node"));
            layouts.put(id, NodeLayout.at(id, (index % 40) * 190.0, (index / 40) * 135.0, 150, 92));
            if (index > 0) {
                String edgeId = "e" + index;
                connectors.add(InteractiveCanvasConnector.between(edgeId, "n" + (index - 1), id, ""));
                routes.put(edgeId, ConnectorLayout.straight(edgeId, "n" + (index - 1), id));
            }
        }
        InteractiveCanvasModel full = new InteractiveCanvasModel(nodes, connectors, layouts, routes,
                InteractiveCanvasSelection.empty(), List.of());
        CanvasVirtualizationSettings settings = CanvasVirtualizationSettings.specializedCanvasDefaults();

        CanvasVirtualizationPlan plan = new CanvasViewportVirtualizationPlanner().plan(
                full, CanvasBounds.of(0, 0, 1280, 800), 0.62, settings);

        assertEquals(count, full.visibleNodes().size());
        assertTrue(plan.nodes().size() <= settings.balancedNodeLimit());
        assertTrue(plan.connectors().size() <= settings.balancedConnectorLimit());
        assertTrue(plan.culledNodeCount() > 800);
        assertTrue(plan.nodes().stream().anyMatch(node -> node.id().equals("n0")));

        InteractiveCanvasSelection distantSelection = new InteractiveCanvasSelection(
                Set.of("n999"), Set.of("e999"), null);
        InteractiveCanvasModel selected = new InteractiveCanvasModel(
                nodes, connectors, layouts, routes, distantSelection, List.of());
        CanvasVirtualizationPlan selectedPlan = new CanvasViewportVirtualizationPlanner().plan(
                selected, CanvasBounds.of(0, 0, 1280, 800), 0.62, settings);

        assertFalse(selectedPlan.materializedNodeIds().contains("n999"));
        assertFalse(selectedPlan.materializedConnectorIds().contains("e999"));
        InteractiveCanvasModel selectedProjection = selected.materializedView(
                selectedPlan.nodes(), selectedPlan.connectors());
        assertTrue(selectedProjection.selection().isNodeSelected("n999"));
        assertTrue(selectedProjection.selection().isConnectorSelected("e999"));
    }
}
