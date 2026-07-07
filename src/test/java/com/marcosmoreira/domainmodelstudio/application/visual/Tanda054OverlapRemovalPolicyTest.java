package com.marcosmoreira.domainmodelstudio.application.visual;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertFalse;

import com.marcosmoreira.domainmodelstudio.application.layout.DiagramNodeBounds;
import com.marcosmoreira.domainmodelstudio.domain.diagram.DiagramElementId;
import com.marcosmoreira.domainmodelstudio.domain.layout.DiagramPoint;
import com.marcosmoreira.domainmodelstudio.domain.layout.NodeLayout;
import java.util.ArrayList;
import java.util.Collections;
import java.util.List;
import java.util.Map;
import org.junit.jupiter.api.Test;

class Tanda054OverlapRemovalPolicyTest {

    private final UmlClassOverlapRemovalPolicy policy = new UmlClassOverlapRemovalPolicy();

    @Test
    void removesResidualOverlapsAndPreservesSameLayerAsHorizontalSweep() {
        List<VisualNodeReference> nodes = List.of(
                node("a", 220, 120, 1, 0, 0),
                node("b", 240, 140, 2, 0, 1),
                node("c", 200, 120, 3, 1, 0));
        Map<DiagramElementId, DiagramPoint> initial = Map.of(
                id("a"), DiagramPoint.of(100, 100),
                id("b"), DiagramPoint.of(140, 110),
                id("c"), DiagramPoint.of(150, 130));

        Map<DiagramElementId, DiagramPoint> resolved = policy.resolve(nodes, initial, 30, 40);

        assertFalse(overlaps(nodes.get(0), resolved.get(id("a")), nodes.get(1), resolved.get(id("b")), 30, 40));
        assertFalse(overlaps(nodes.get(0), resolved.get(id("a")), nodes.get(2), resolved.get(id("c")), 30, 40));
        assertFalse(overlaps(nodes.get(1), resolved.get(id("b")), nodes.get(2), resolved.get(id("c")), 30, 40));
        assertEquals(100.0, resolved.get(id("a")).y());
        assertEquals(110.0, resolved.get(id("b")).y());
    }

    @Test
    void resultIsDeterministicWhenInputOrderChanges() {
        List<VisualNodeReference> nodes = new ArrayList<>(List.of(
                node("a", 220, 120, 1, 0, 0),
                node("b", 220, 120, 2, 0, 1),
                node("c", 220, 120, 3, 1, 0)));
        Map<DiagramElementId, DiagramPoint> initial = Map.of(
                id("a"), DiagramPoint.of(80, 80),
                id("b"), DiagramPoint.of(80, 80),
                id("c"), DiagramPoint.of(80, 80));

        Map<DiagramElementId, DiagramPoint> first = policy.resolve(nodes, initial, 24, 32);
        Collections.reverse(nodes);
        Map<DiagramElementId, DiagramPoint> second = policy.resolve(nodes, initial, 24, 32);

        assertEquals(first, second);
    }

    private static boolean overlaps(
            VisualNodeReference a,
            DiagramPoint ap,
            VisualNodeReference b,
            DiagramPoint bp,
            double hGap,
            double vGap
    ) {
        NodeLayout an = NodeLayout.at(a.layoutId().value(), ap.x(), ap.y(), a.preferredWidth(), a.preferredHeight());
        NodeLayout bn = NodeLayout.at(b.layoutId().value(), bp.x(), bp.y(), b.preferredWidth(), b.preferredHeight());
        DiagramNodeBounds ab = DiagramNodeBounds.from(an);
        DiagramNodeBounds bb = DiagramNodeBounds.from(bn);
        return ab.x() < bb.right() + hGap && ab.right() + hGap > bb.x()
                && ab.y() < bb.bottom() + vGap && ab.bottom() + vGap > bb.y();
    }

    private static VisualNodeReference node(String suffix, double width, double height, int order, int level, int slot) {
        return new VisualNodeReference(id(suffix), width, height, order, level, slot);
    }

    private static DiagramElementId id(String suffix) {
        return DiagramElementId.of("uml-class:" + suffix);
    }
}
