package com.marcosmoreira.domainmodelstudio.application.visual;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertTrue;

import com.marcosmoreira.domainmodelstudio.domain.freegraph.*;
import java.time.LocalDate;
import java.util.List;
import org.junit.jupiter.api.Test;

class ForceDirectedGraphLayoutPolicyTest {
    @Test
    void layoutIsDeterministicAndSeparatesDenseNodes() {
        List<FreeGraphNode> nodes = List.of(node("a"), node("b"), node("c"), node("d"), node("e"));
        List<FreeGraphEdge> edges = List.of(edge("ab", "a", "b"), edge("ac", "a", "c"),
                edge("ad", "a", "d"), edge("ae", "a", "e"), edge("bc", "b", "c"));
        FreeGraphDocument document = new FreeGraphDocument("demo", "borrador", LocalDate.now(),
                FreeGraphKind.UNDIRECTED, nodes, edges, "");
        ForceDirectedGraphLayoutPolicy policy = new ForceDirectedGraphLayoutPolicy();

        var first = policy.positions(document);
        var second = policy.positions(document);

        assertEquals(first, second);
        assertEquals(nodes.size(), first.size());
        for (int i = 0; i < nodes.size(); i++) for (int j = i + 1; j < nodes.size(); j++) {
            var left = first.get(nodes.get(i).id());
            var right = first.get(nodes.get(j).id());
            assertTrue(Math.hypot(left.x() - right.x(), left.y() - right.y()) > 70.0);
        }
    }

    private static FreeGraphNode node(String id) {
        return new FreeGraphNode(id, id, "", 0);
    }

    private static FreeGraphEdge edge(String id, String source, String target) {
        return new FreeGraphEdge(id, source, target, FreeGraphEdgeDirection.UNDIRECTED, "", "");
    }
}
