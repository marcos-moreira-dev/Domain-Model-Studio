package com.marcosmoreira.domainmodelstudio.application.visual;

import static org.junit.jupiter.api.Assertions.assertTrue;
import com.marcosmoreira.domainmodelstudio.domain.freegraph.*;
import java.time.LocalDate;
import java.util.List;
import org.junit.jupiter.api.Test;

class DirectedAndDisconnectedGraphLayoutTest {
    @Test void directedEdgesAdvanceFromLeftToRight() {
        FreeGraphDocument document = document(FreeGraphKind.DIRECTED,
                List.of(node("a"), node("b"), node("c")), List.of(edge("ab", "a", "b"), edge("bc", "b", "c")));
        var positions = new DirectedGraphLayoutPolicy().positions(document);
        assertTrue(positions.get("a").x() < positions.get("b").x());
        assertTrue(positions.get("b").x() < positions.get("c").x());
    }

    @Test void disconnectedComponentsReceiveSeparatePackedAreas() {
        FreeGraphDocument document = document(FreeGraphKind.UNDIRECTED,
                List.of(node("a"), node("b"), node("x"), node("y")), List.of(edge("ab", "a", "b"), edge("xy", "x", "y")));
        var positions = new ForceDirectedGraphLayoutPolicy().positions(document);
        double firstCenter = (positions.get("a").x() + positions.get("b").x()) / 2.0;
        double secondCenter = (positions.get("x").x() + positions.get("y").x()) / 2.0;
        assertTrue(Math.abs(firstCenter - secondCenter) > 200.0);
    }

    private static FreeGraphDocument document(FreeGraphKind kind, List<FreeGraphNode> nodes, List<FreeGraphEdge> edges) {
        return new FreeGraphDocument("demo", "borrador", LocalDate.now(), kind, nodes, edges, "");
    }
    private static FreeGraphNode node(String id) { return new FreeGraphNode(id, id, "", 0); }
    private static FreeGraphEdge edge(String id, String source, String target) { return new FreeGraphEdge(id, source, target, FreeGraphEdgeDirection.DIRECTED, "", ""); }
}
