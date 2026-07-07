package com.marcosmoreira.domainmodelstudio.application.visual;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertFalse;
import static org.junit.jupiter.api.Assertions.assertTrue;

import com.marcosmoreira.domainmodelstudio.domain.diagram.DiagramElementId;
import com.marcosmoreira.domainmodelstudio.domain.layout.ConnectorPathKind;
import com.marcosmoreira.domainmodelstudio.domain.layout.NodeLayout;
import java.util.List;
import org.junit.jupiter.api.Test;

class Tanda054UmlRoutingIntegrationTest {

    @Test
    void generatedUmlRelationUsesAdvancedOrthogonalRoutingWhileOtherConnectorsStayOutsideThisPolicy() {
        UmlClassOrthogonalRoutingService service = new UmlClassOrthogonalRoutingService();
        NodeLayout source = NodeLayout.at("uml-class:a", 40, 140, 120, 80);
        NodeLayout obstacle = NodeLayout.at("uml-class:middle", 260, 90, 180, 180);
        NodeLayout target = NodeLayout.at("uml-class:b", 560, 140, 120, 80);
        VisualConnectorReference relation = new VisualConnectorReference(
                DiagramElementId.of("uml-relation:r1"), source.elementId(), target.elementId());

        var routed = service.route(relation, List.of(source, obstacle, target));

        assertTrue(routed.isPresent());
        assertEquals(ConnectorPathKind.ORTHOGONAL, routed.orElseThrow().pathKind());
        assertFalse(routed.orElseThrow().bendPoints().isEmpty());

        VisualConnectorReference other = new VisualConnectorReference(
                DiagramElementId.of("dependency:x"), source.elementId(), target.elementId());
        assertTrue(service.route(other, List.of(source, obstacle, target)).isEmpty());
    }
}
