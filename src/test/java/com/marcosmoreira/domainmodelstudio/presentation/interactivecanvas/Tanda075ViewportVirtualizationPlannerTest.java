package com.marcosmoreira.domainmodelstudio.presentation.interactivecanvas;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertFalse;
import static org.junit.jupiter.api.Assertions.assertTrue;

import com.marcosmoreira.domainmodelstudio.domain.diagram.DiagramElementId;
import com.marcosmoreira.domainmodelstudio.domain.layout.AnchorSide;
import com.marcosmoreira.domainmodelstudio.domain.layout.BendPoint;
import com.marcosmoreira.domainmodelstudio.domain.layout.ConnectorLayout;
import com.marcosmoreira.domainmodelstudio.domain.layout.ConnectorMarker;
import com.marcosmoreira.domainmodelstudio.domain.layout.ConnectorPathKind;
import com.marcosmoreira.domainmodelstudio.domain.layout.MarkerOrientation;
import com.marcosmoreira.domainmodelstudio.domain.layout.NodeLayout;
import java.util.ArrayList;
import java.util.LinkedHashMap;
import java.util.List;
import java.util.Map;
import java.util.Set;
import org.junit.jupiter.api.Test;

class Tanda075ViewportVirtualizationPlannerTest {

    @Test
    void largeModelShouldKeepFullSnapshotButBoundJavaFxMaterializationNearViewport() {
        InteractiveCanvasModel full = gridModel(240, 20);
        CanvasVirtualizationSettings settings = CanvasVirtualizationSettings.umlClassDefaults();
        CanvasViewportVirtualizationPlanner planner = new CanvasViewportVirtualizationPlanner();

        CanvasVirtualizationPlan plan = planner.plan(
                full,
                CanvasBounds.of(0, 0, 900, 650),
                0.55,
                settings);

        assertEquals(240, full.visibleNodes().size());
        assertTrue(plan.nodes().size() <= settings.balancedNodeLimit());
        assertTrue(plan.connectors().size() <= settings.balancedConnectorLimit());
        assertTrue(plan.culledNodeCount() > 0);
        assertTrue(plan.nodes().stream().anyMatch(node -> node.id().equals("n0")));
        assertFalse(plan.nodes().stream().anyMatch(node -> node.id().equals("n239")));
    }

    @Test
    void zoomShouldChangeLodBudgetWithoutDeletingSelectionOutsideViewport() {
        InteractiveCanvasModel full = gridModel(240, 20);
        CanvasViewportVirtualizationPlanner planner = new CanvasViewportVirtualizationPlanner();
        CanvasVirtualizationSettings settings = CanvasVirtualizationSettings.umlClassDefaults();
        CanvasBounds viewport = CanvasBounds.of(0, 0, 1200, 800);

        CanvasVirtualizationPlan overview = planner.plan(full, viewport, 0.20, settings);
        CanvasVirtualizationPlan detail = planner.plan(full, viewport, 1.20, settings);
        InteractiveCanvasModel materialized = full.materializedView(overview.nodes(), overview.connectors());

        assertEquals(CanvasVirtualizationLevelOfDetail.OVERVIEW, overview.levelOfDetail());
        assertEquals(CanvasVirtualizationLevelOfDetail.DETAIL, detail.levelOfDetail());
        assertTrue(overview.nodes().size() <= settings.overviewNodeLimit());
        assertTrue(detail.nodes().size() <= settings.detailNodeLimit());
        assertTrue(full.selection().isNodeSelected("n239"));
        assertTrue(materialized.selection().isNodeSelected("n239"),
                "Virtualizar no debe borrar una selección semántica fuera del viewport.");
    }

    @Test
    void connectorCrossingViewportShouldRemainMaterializableEvenWithEndpointsOutside() {
        List<InteractiveCanvasNode> nodes = List.of(
                InteractiveCanvasNode.of("left", "Left", "class"),
                InteractiveCanvasNode.of("right", "Right", "class"));
        InteractiveCanvasConnector connector = InteractiveCanvasConnector.between("c", "left", "right", "cross");
        Map<String, NodeLayout> nodeLayouts = Map.of(
                "left", NodeLayout.at("left", -2000, 100, 120, 80),
                "right", NodeLayout.at("right", 2400, 100, 120, 80));
        ConnectorLayout route = new ConnectorLayout(
                DiagramElementId.of("c"), DiagramElementId.of("left"), DiagramElementId.of("right"),
                AnchorSide.RIGHT, AnchorSide.LEFT, ConnectorPathKind.ORTHOGONAL,
                List.of(new BendPoint(300, 180), new BendPoint(700, 180)),
                ConnectorMarker.NONE, ConnectorMarker.NONE,
                MarkerOrientation.AUTO, MarkerOrientation.AUTO, true);
        InteractiveCanvasModel model = new InteractiveCanvasModel(
                nodes, List.of(connector), nodeLayouts, Map.of("c", route),
                InteractiveCanvasSelection.empty(), List.of());
        CanvasVirtualizationSettings settings = new CanvasVirtualizationSettings(
                1, 80, 0.34, 0.86,
                1, 1, 1,
                4, 4, 4);

        CanvasVirtualizationPlan plan = new CanvasViewportVirtualizationPlanner().plan(
                model, CanvasBounds.of(250, 100, 600, 300), 0.6, settings);

        assertTrue(plan.connectors().stream().anyMatch(item -> item.id().equals("c")));
        InteractiveCanvasModel materialized = model.materializedView(plan.nodes(), plan.connectors());
        assertTrue(materialized.layoutForNode("left").isPresent());
        assertTrue(materialized.layoutForNode("right").isPresent());
        assertTrue(materialized.nodes().stream().noneMatch(item -> item.id().equals("left") || item.id().equals("right")),
                "Conservar geometría auxiliar no debe materializar nodos JavaFX fuera del viewport.");
    }

    private static InteractiveCanvasModel gridModel(int nodeCount, int columns) {
        List<InteractiveCanvasNode> nodes = new ArrayList<>();
        List<InteractiveCanvasConnector> connectors = new ArrayList<>();
        Map<String, NodeLayout> nodeLayouts = new LinkedHashMap<>();
        Map<String, ConnectorLayout> connectorLayouts = new LinkedHashMap<>();
        for (int index = 0; index < nodeCount; index++) {
            String id = "n" + index;
            nodes.add(InteractiveCanvasNode.of(id, id, "class"));
            double x = (index % columns) * 180.0;
            double y = (index / columns) * 130.0;
            nodeLayouts.put(id, NodeLayout.at(id, x, y, 140, 90));
            if (index > 0) {
                String connectorId = "c" + index;
                connectors.add(InteractiveCanvasConnector.between(connectorId, "n" + (index - 1), id, ""));
                connectorLayouts.put(connectorId, ConnectorLayout.straight(connectorId, "n" + (index - 1), id));
            }
        }
        return new InteractiveCanvasModel(
                nodes,
                connectors,
                nodeLayouts,
                connectorLayouts,
                new InteractiveCanvasSelection(Set.of("n239"), Set.of(), null),
                List.of());
    }
}
