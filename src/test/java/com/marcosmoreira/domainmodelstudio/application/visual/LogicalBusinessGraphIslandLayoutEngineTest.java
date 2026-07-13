package com.marcosmoreira.domainmodelstudio.application.visual;

import static org.junit.jupiter.api.Assertions.*;

import com.marcosmoreira.domainmodelstudio.domain.logicalbusinessgraph.LogicalBusinessGraphDocument;
import java.util.List;
import org.junit.jupiter.api.Test;

class LogicalBusinessGraphIslandLayoutEngineTest {

    @Test void islandLayoutIsDeterministicCompactAndOverlapFree() {
        LogicalBusinessGraphDocument document = LogicalBusinessGraphIslandPartitionerTest.twoFlowDocument();
        GraphLayoutRequest request = request(document);
        var engine = new LogicalBusinessGraphIslandLayoutEngine();

        GraphLayoutResult first = engine.layout(document, request);
        GraphLayoutResult second = engine.layout(document, request);

        assertEquals(first.positions(), second.positions());
        assertEquals(document.nodes().size(), first.positions().size());
        assertEquals(0, first.overlaps());
        assertTrue(first.positions().values().stream().mapToDouble(ForceDirectedGraphLayoutPolicy.Position::x)
                .max().orElseThrow() < 8_000.0);
        assertTrue(first.positions().values().stream().mapToDouble(ForceDirectedGraphLayoutPolicy.Position::y)
                .max().orElseThrow() < 8_000.0);
    }

    @Test void nodesInsideEachFlowRemainCloserThanTheSeparateFlowRoots() {
        LogicalBusinessGraphDocument document = LogicalBusinessGraphIslandPartitionerTest.twoFlowDocument();
        GraphLayoutResult result = new LogicalBusinessGraphIslandLayoutEngine().layout(document, request(document));
        var positions = result.positions();
        double localDistance = distance(positions.get("FL-001"), positions.get("CU-001"));
        double islandDistance = distance(positions.get("FL-001"), positions.get("FL-002"));
        assertTrue(localDistance < islandDistance, "Los colaboradores de un flujo deben leerse como una isla compacta.");
    }

    private static GraphLayoutRequest request(LogicalBusinessGraphDocument document) {
        List<GraphLayoutNode> nodes = document.nodes().stream().map(node -> new GraphLayoutNode(
                node.code(), 226, 124, switch (node.kind()) {
                    case MACRO_FLOW -> 0; case FLOW -> 1; case USE_CASE -> 2; case ACTION -> 3; default -> 4;
                }, 0)).toList();
        List<GraphLayoutEdge> edges = document.edges().stream().map(edge ->
                new GraphLayoutEdge(edge.id(), edge.sourceCode(), edge.targetCode(), 1.0, true)).toList();
        return new GraphLayoutRequest(nodes, edges, GraphLayoutRequest.Mode.HIERARCHICAL, 190, 116, 5);
    }

    private static double distance(ForceDirectedGraphLayoutPolicy.Position a,
                                   ForceDirectedGraphLayoutPolicy.Position b) {
        return Math.hypot(a.x() - b.x(), a.y() - b.y());
    }
}
