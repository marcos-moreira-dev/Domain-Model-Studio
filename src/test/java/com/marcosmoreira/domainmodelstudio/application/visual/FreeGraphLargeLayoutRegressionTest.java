package com.marcosmoreira.domainmodelstudio.application.visual;

import static org.junit.jupiter.api.Assertions.*;
import com.marcosmoreira.domainmodelstudio.domain.freegraph.*;
import java.time.LocalDate;
import java.util.ArrayList;
import java.util.List;
import org.junit.jupiter.api.Test;

class FreeGraphLargeLayoutRegressionTest {
    @Test void hundredsOfNodesReceiveFiniteDeterministicBudgetedPositions() {
        int count = 320;
        List<FreeGraphNode> nodes = new ArrayList<>();
        List<FreeGraphEdge> edges = new ArrayList<>();
        for (int index = 0; index < count; index++) {
            nodes.add(new FreeGraphNode("n" + index, "Nodo " + index, "", index));
            if (index > 0) edges.add(new FreeGraphEdge("e" + index, "n" + (index - 1), "n" + index,
                    FreeGraphEdgeDirection.UNDIRECTED, "", ""));
            if (index > 7 && index % 7 == 0) edges.add(new FreeGraphEdge("x" + index, "n" + (index - 7), "n" + index,
                    FreeGraphEdgeDirection.UNDIRECTED, "", ""));
        }
        FreeGraphDocument document = new FreeGraphDocument("grande", "borrador", LocalDate.now(),
                FreeGraphKind.UNDIRECTED, nodes, edges, "");

        var positions = new ForceDirectedGraphLayoutPolicy().positions(document);

        assertEquals(count, positions.size());
        assertEquals(76, ForceDirectedGraphLayoutPolicy.iterationBudget(count));
        assertTrue(positions.values().stream().allMatch(point ->
                Double.isFinite(point.x()) && Double.isFinite(point.y()) && point.x() >= 0 && point.y() >= 0));
    }
}
