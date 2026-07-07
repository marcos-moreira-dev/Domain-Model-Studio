package com.marcosmoreira.domainmodelstudio.application.visual;

import static org.junit.jupiter.api.Assertions.assertNotEquals;
import static org.junit.jupiter.api.Assertions.assertTrue;

import com.marcosmoreira.domainmodelstudio.application.layout.OrthogonalRouteReservationMap;
import com.marcosmoreira.domainmodelstudio.domain.diagram.DiagramElementId;
import com.marcosmoreira.domainmodelstudio.domain.layout.DiagramPoint;
import com.marcosmoreira.domainmodelstudio.domain.layout.NodeLayout;
import java.util.List;
import java.util.Set;
import org.junit.jupiter.api.Test;

class Tanda072AdvancedRoutingNetworkTest {

    @Test
    void reservationCostAllowsOnlyExplicitHomogeneousTrunkSharing() {
        OrthogonalRouteReservationMap reservations = new OrthogonalRouteReservationMap();
        List<DiagramPoint> trunk = List.of(DiagramPoint.of(0, 100), DiagramPoint.of(200, 100));
        reservations.reserve(trunk, "DEPENDENCY", Set.of("dependency|s|hub|right"));

        double homogeneous = reservations.penalty(
                trunk, "DEPENDENCY", Set.of("dependency|s|hub|right"));
        double sameKindWithoutHub = reservations.penalty(trunk, "DEPENDENCY", Set.of());
        double incompatible = reservations.penalty(
                trunk, "ASSOCIATION", Set.of("dependency|s|hub|right"));

        assertTrue(homogeneous < sameKindWithoutHub);
        assertTrue(sameKindWithoutHub < incompatible);
        assertTrue(reservations.horizontalLaneCandidates(18.0).contains(82.0));
        assertTrue(reservations.horizontalLaneCandidates(18.0).contains(118.0));
    }

    @Test
    void mixedSemanticsBetweenSameNodesDoNotReuseExactlyTheSameRoute() {
        NodeLayout source = NodeLayout.at("uml-class:a", 60, 120, 160, 90);
        NodeLayout target = NodeLayout.at("uml-class:b", 620, 120, 160, 90);
        VisualConnectorReference association = relation("a1", source, target, "ASSOCIATION");
        VisualConnectorReference dependency = relation("d1", source, target, "DEPENDENCY");

        UmlClassOrthogonalRoutingService service = new UmlClassOrthogonalRoutingService();
        UmlClassRoutingContext context = service.prepare(
                List.of(source, target), List.of(association, dependency));

        var first = service.route(association, context).orElseThrow();
        var second = service.route(dependency, context).orElseThrow();

        assertNotEquals(first.bendPoints(), second.bendPoints(),
                "semánticas incompatibles no deben quedar superpuestas como un bundle falso");
    }

    private static VisualConnectorReference relation(
            String id, NodeLayout source, NodeLayout target, String kind
    ) {
        return new VisualConnectorReference(
                DiagramElementId.of("uml-relation:" + id), source.elementId(), target.elementId(), kind);
    }
}
