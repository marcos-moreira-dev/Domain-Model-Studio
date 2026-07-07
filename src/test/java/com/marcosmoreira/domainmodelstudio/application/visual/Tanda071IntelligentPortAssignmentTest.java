package com.marcosmoreira.domainmodelstudio.application.visual;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertNotEquals;
import static org.junit.jupiter.api.Assertions.assertTrue;

import com.marcosmoreira.domainmodelstudio.application.layout.DiagramObstacleMap;
import com.marcosmoreira.domainmodelstudio.domain.diagram.DiagramElementId;
import com.marcosmoreira.domainmodelstudio.domain.layout.AnchorSide;
import com.marcosmoreira.domainmodelstudio.domain.layout.ConnectorPathKind;
import com.marcosmoreira.domainmodelstudio.domain.layout.NodeLayout;
import java.util.LinkedHashMap;
import java.util.List;
import java.util.Map;
import org.junit.jupiter.api.Test;

class Tanda071IntelligentPortAssignmentTest {

    @Test
    void inheritanceUsesCoherentVerticalPortsWhenTargetIsAboveSource() {
        NodeLayout child = NodeLayout.at("uml-class:child", 100, 320, 180, 100);
        NodeLayout base = NodeLayout.at("uml-class:base", 100, 60, 180, 100);
        VisualConnectorReference inheritance = relation(
                "inheritance", child, base, "INHERITANCE");

        var routed = new UmlClassOrthogonalRoutingService()
                .route(inheritance, List.of(child, base))
                .orElseThrow();

        assertEquals(AnchorSide.TOP, routed.sourceAnchor());
        assertEquals(AnchorSide.BOTTOM, routed.targetAnchor());
        assertEquals(ConnectorPathKind.ORTHOGONAL, routed.pathKind());
    }

    @Test
    void obstacleInFrontOfNaturalPortCanChangeTheChosenExitSide() {
        NodeLayout source = NodeLayout.at("uml-class:source", 100, 100, 180, 100);
        NodeLayout obstacle = NodeLayout.at("uml-class:obstacle", 300, 90, 160, 120);
        NodeLayout target = NodeLayout.at("uml-class:target", 600, 100, 180, 100);
        VisualConnectorReference dependency = relation(
                "dependency", source, target, "DEPENDENCY");
        Map<DiagramElementId, NodeLayout> nodes = new LinkedHashMap<>();
        List.of(source, obstacle, target).forEach(node -> nodes.put(node.elementId(), node));

        UmlClassPortAssignment assignment = new UmlClassPortAssignmentPolicy()
                .assign(List.of(dependency), nodes, DiagramObstacleMap.fromNodes(List.copyOf(nodes.values())))
                .get(dependency.layoutId());

        assertNotEquals(AnchorSide.RIGHT, assignment.sourceSide());
        assertTrue(assignment.cost() >= 0.0);
    }

    @Test
    void batchPreparationPersistsExplicitPortsInsteadOfAutoAnchors() {
        NodeLayout source = NodeLayout.at("uml-class:a", 40, 140, 120, 80);
        NodeLayout target = NodeLayout.at("uml-class:b", 560, 140, 120, 80);
        VisualConnectorReference association = relation(
                "association", source, target, "ASSOCIATION");
        UmlClassOrthogonalRoutingService service = new UmlClassOrthogonalRoutingService();
        UmlClassRoutingContext context = service.prepare(List.of(source, target), List.of(association));

        var routed = service.route(association, context).orElseThrow();

        assertNotEquals(AnchorSide.AUTO, routed.sourceAnchor());
        assertNotEquals(AnchorSide.AUTO, routed.targetAnchor());
        assertTrue(context.portAssignments().containsKey(association.layoutId()));
    }

    private static VisualConnectorReference relation(
            String id,
            NodeLayout source,
            NodeLayout target,
            String kind
    ) {
        return new VisualConnectorReference(
                DiagramElementId.of("uml-relation:" + id),
                source.elementId(),
                target.elementId(),
                kind);
    }
}
