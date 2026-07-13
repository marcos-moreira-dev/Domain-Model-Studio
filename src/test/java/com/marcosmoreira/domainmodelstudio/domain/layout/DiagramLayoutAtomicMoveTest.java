package com.marcosmoreira.domainmodelstudio.domain.layout;

import static org.junit.jupiter.api.Assertions.assertEquals;
import com.marcosmoreira.domainmodelstudio.domain.diagram.DiagramElementId;
import com.marcosmoreira.domainmodelstudio.domain.notation.NotationType;
import java.util.List;
import java.util.Set;
import org.junit.jupiter.api.Test;

class DiagramLayoutAtomicMoveTest {
    @Test void movesOnlyTheSelectedNodesAndPreservesConnectors() {
        DiagramElementId a = DiagramElementId.of("a");
        DiagramElementId b = DiagramElementId.of("b");
        DiagramElementId c = DiagramElementId.of("c");
        DiagramLayout layout = new DiagramLayout(NotationType.CHEN,
                List.of(node(a, 10, 20), node(b, 40, 50), node(c, 70, 80)), List.of());
        DiagramLayout moved = layout.moveNodesBy(Set.of(a, b), 15, -5);
        assertEquals(25, moved.nodeFor(a).orElseThrow().x());
        assertEquals(15, moved.nodeFor(a).orElseThrow().y());
        assertEquals(55, moved.nodeFor(b).orElseThrow().x());
        assertEquals(70, moved.nodeFor(c).orElseThrow().x());
    }
    private static NodeLayout node(DiagramElementId id, double x, double y) {
        return new NodeLayout(id, DiagramPoint.of(x, y), DiagramSize.of(100, 60), true, false);
    }
}
