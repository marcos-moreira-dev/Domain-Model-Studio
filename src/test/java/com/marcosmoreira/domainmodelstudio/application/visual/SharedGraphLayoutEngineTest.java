package com.marcosmoreira.domainmodelstudio.application.visual;

import static org.junit.jupiter.api.Assertions.*;

import java.util.List;
import java.util.ArrayList;
import com.marcosmoreira.domainmodelstudio.domain.diagram.DiagramElementId;
import com.marcosmoreira.domainmodelstudio.domain.layout.ConnectorPathKind;
import com.marcosmoreira.domainmodelstudio.domain.layout.NodeLayout;
import org.junit.jupiter.api.Test;

class SharedGraphLayoutEngineTest {

    @Test void hierarchicalLayoutIsDeterministicAndKeepsBoxesSeparated() {
        GraphLayoutRequest request = new GraphLayoutRequest(
                List.of(node("a", 0), node("b", 1), node("c", 1), node("d", 2)),
                List.of(edge("ab", "a", "b", true), edge("ac", "a", "c", true),
                        edge("bd", "b", "d", true), edge("cd", "c", "d", true)),
                GraphLayoutRequest.Mode.HIERARCHICAL, 180, 110, 5);

        GraphLayoutResult first = new SharedGraphLayoutEngine().layout(request);
        GraphLayoutResult second = new SharedGraphLayoutEngine().layout(request);

        assertEquals(first.positions(), second.positions());
        assertEquals(0, first.overlaps());
        assertEquals(4, first.positions().size());
        assertTrue(first.positions().get("a").x() < first.positions().get("d").x());
    }

    @Test void cyclesAndDisconnectedComponentsRemainFiniteAndSeparated() {
        GraphLayoutRequest request = new GraphLayoutRequest(
                List.of(node("a", -1), node("b", -1), node("c", -1), node("isolated", -1)),
                List.of(edge("ab", "a", "b", true), edge("bc", "b", "c", true), edge("ca", "c", "a", true)),
                GraphLayoutRequest.Mode.HIERARCHICAL, 170, 105, 4);

        GraphLayoutResult result = new SharedGraphLayoutEngine().layout(request);

        assertEquals(4, result.positions().size());
        assertEquals(0, result.overlaps());
        assertTrue(result.positions().values().stream().allMatch(point -> Double.isFinite(point.x()) && Double.isFinite(point.y())));
    }

    @Test void organicProfileAlsoRemovesNodeOverlaps() {
        GraphLayoutRequest request = new GraphLayoutRequest(
                List.of(node("a", -1), node("b", -1), node("c", -1), node("d", -1), node("e", -1)),
                List.of(edge("ab", "a", "b", false), edge("ac", "a", "c", false),
                        edge("ad", "a", "d", false), edge("ae", "a", "e", false)),
                GraphLayoutRequest.Mode.ORGANIC, 150, 100, 5);

        GraphLayoutResult result = new SharedGraphLayoutEngine().layout(request);

        assertEquals(0, result.overlaps());
        assertEquals(5, result.positions().size());
    }

    @Test void graphRoutingLeavesBendPointsForExplicitUserEditingOnly() {
        DiagramElementId sourceId = DiagramElementId.of("free-graph-node:a");
        DiagramElementId firstTarget = DiagramElementId.of("free-graph-node:b");
        DiagramElementId secondTarget = DiagramElementId.of("free-graph-node:c");
        List<VisualConnectorReference> references = List.of(
                new VisualConnectorReference(DiagramElementId.of("free-graph-edge:ab"), sourceId, firstTarget),
                new VisualConnectorReference(DiagramElementId.of("free-graph-edge:ac"), sourceId, secondTarget));
        var routes = new GraphConnectorRoutingPolicy().routes(references, List.of(
                NodeLayout.at(sourceId.value(), 0, 100, 180, 110),
                NodeLayout.at(firstTarget.value(), 600, 0, 180, 110),
                NodeLayout.at(secondTarget.value(), 600, 260, 180, 110)));

        assertEquals(ConnectorPathKind.STRAIGHT, routes.get(references.getFirst().layoutId()).pathKind());
        assertTrue(routes.get(references.getFirst().layoutId()).bendPoints().isEmpty());
        assertTrue(routes.get(references.getLast().layoutId()).bendPoints().isEmpty());
    }

    @Test void mediumDenseGraphKeepsEveryNodeAndNoOverlap() {
        List<GraphLayoutNode> nodes = new ArrayList<>();
        List<GraphLayoutEdge> edges = new ArrayList<>();
        for (int index = 0; index < 180; index++) {
            nodes.add(new GraphLayoutNode("n" + index, 190, 120, index / 30, 0));
            if (index > 0) edges.add(edge("chain" + index, "n" + (index - 1), "n" + index, true));
            if (index >= 30) edges.add(edge("skip" + index, "n" + (index - 30), "n" + index, true));
        }
        GraphLayoutResult result = new SharedGraphLayoutEngine().layout(new GraphLayoutRequest(
                nodes, edges, GraphLayoutRequest.Mode.HIERARCHICAL, 180, 110, 12));

        assertEquals(180, result.positions().size());
        assertEquals(0, result.overlaps());
    }

    private static GraphLayoutNode node(String id, int layer) {
        return new GraphLayoutNode(id, 190, 120, layer, 0);
    }

    private static GraphLayoutEdge edge(String id, String source, String target, boolean directed) {
        return new GraphLayoutEdge(id, source, target, 1.0, directed);
    }
}
