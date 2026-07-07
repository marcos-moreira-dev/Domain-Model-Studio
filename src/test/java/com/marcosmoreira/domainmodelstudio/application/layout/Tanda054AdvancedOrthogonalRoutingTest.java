package com.marcosmoreira.domainmodelstudio.application.layout;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertFalse;
import static org.junit.jupiter.api.Assertions.assertTrue;

import com.marcosmoreira.domainmodelstudio.domain.layout.AnchorSide;
import com.marcosmoreira.domainmodelstudio.domain.layout.BendPoint;
import com.marcosmoreira.domainmodelstudio.domain.layout.DiagramPoint;
import com.marcosmoreira.domainmodelstudio.domain.layout.NodeLayout;
import java.util.ArrayList;
import java.util.List;
import java.util.Set;
import org.junit.jupiter.api.Test;

class Tanda054AdvancedOrthogonalRoutingTest {

    private final OrthogonalDiagramRoutingEngine engine = new OrthogonalDiagramRoutingEngine();

    @Test
    void routesAroundIntermediateObstacleUsingClearOrthogonalChannel() {
        NodeLayout source = NodeLayout.at("source", 40, 140, 120, 80);
        NodeLayout obstacle = NodeLayout.at("obstacle", 260, 90, 180, 180);
        NodeLayout target = NodeLayout.at("target", 560, 140, 120, 80);
        List<NodeLayout> nodes = List.of(source, obstacle, target);
        DiagramObstacleMap map = DiagramObstacleMap.fromNodes(nodes);

        List<BendPoint> bends = engine.route(
                source, target, AnchorSide.AUTO, AnchorSide.AUTO, map,
                new AutoLayoutProfile(0, 0, 80, 80, 3, 16, 34));

        assertFalse(bends.isEmpty());
        List<DiagramPoint> route = routePoints(source, target, bends);
        assertTrue(isOrthogonal(route));
        assertFalse(map.routeCrossesObstacle(segments(route), Set.of(source.elementId(), target.elementId()), 16));
    }

    @Test
    void routingIsDeterministicAndSimplifiesCollinearPoints() {
        NodeLayout source = NodeLayout.at("source", 40, 80, 100, 70);
        NodeLayout o1 = NodeLayout.at("o1", 220, 40, 140, 150);
        NodeLayout o2 = NodeLayout.at("o2", 420, 130, 150, 150);
        NodeLayout target = NodeLayout.at("target", 680, 90, 110, 70);
        DiagramObstacleMap map = DiagramObstacleMap.fromNodes(List.of(source, o1, o2, target));
        AutoLayoutProfile profile = new AutoLayoutProfile(0, 0, 80, 80, 3, 14, 30);

        List<BendPoint> first = engine.route(source, target, AnchorSide.AUTO, AnchorSide.AUTO, map, profile);
        List<BendPoint> second = engine.route(source, target, AnchorSide.AUTO, AnchorSide.AUTO, map, profile);

        assertEquals(first, second);
        List<DiagramPoint> route = routePoints(source, target, first);
        for (int index = 1; index < route.size() - 1; index++) {
            assertFalse(collinear(route.get(index - 1), route.get(index), route.get(index + 1)));
        }
    }

    private static List<DiagramPoint> routePoints(NodeLayout source, NodeLayout target, List<BendPoint> bends) {
        // Para estos escenarios AUTO el origen/destino quedan enfrentados horizontalmente.
        List<DiagramPoint> points = new ArrayList<>();
        points.add(DiagramPoint.of(source.x() + source.width(), source.y() + source.height() / 2.0));
        bends.stream().map(BendPoint::asPoint).forEach(points::add);
        points.add(DiagramPoint.of(target.x(), target.y() + target.height() / 2.0));
        return points;
    }

    private static List<DiagramPointPair> segments(List<DiagramPoint> route) {
        List<DiagramPointPair> result = new ArrayList<>();
        for (int index = 0; index < route.size() - 1; index++) {
            result.add(new DiagramPointPair(route.get(index), route.get(index + 1)));
        }
        return result;
    }

    private static boolean isOrthogonal(List<DiagramPoint> route) {
        return segments(route).stream().allMatch(segment -> segment.isHorizontal() || segment.isVertical());
    }

    private static boolean collinear(DiagramPoint a, DiagramPoint b, DiagramPoint c) {
        return (Math.abs(a.x() - b.x()) < 0.001 && Math.abs(b.x() - c.x()) < 0.001)
                || (Math.abs(a.y() - b.y()) < 0.001 && Math.abs(b.y() - c.y()) < 0.001);
    }
}
