package com.marcosmoreira.domainmodelstudio.application.visual;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertTrue;

import com.marcosmoreira.domainmodelstudio.domain.layout.ConnectorPathKind;
import com.marcosmoreira.domainmodelstudio.domain.layout.NodeLayout;
import com.marcosmoreira.domainmodelstudio.domain.umlclass.UmlRelationKind;
import java.util.List;
import org.junit.jupiter.api.Test;

class Tanda072ProjectedRoutingTest {

    @Test
    void overviewSyntheticConnectorReceivesTransientOrthogonalRoute() {
        NodeLayout sourceModule = NodeLayout.at("uml-module:m1", 40, 60, 260, 220);
        NodeLayout targetModule = NodeLayout.at("uml-module:m2", 640, 60, 260, 220);
        UmlClassProjectedRelation summarized = new UmlClassProjectedRelation(
                "t056|m:m1->m:m2|dependency",
                UmlClassProjectionEndpoint.module("m1"),
                UmlClassProjectionEndpoint.module("m2"),
                UmlRelationKind.DEPENDENCY,
                "Dependencia · 4",
                List.of("d1", "d2", "d3", "d4"));

        var routed = new UmlClassProjectedRelationRoutingService()
                .route(List.of(summarized), List.of(sourceModule, targetModule));
        var layout = routed.values().stream().findFirst().orElseThrow();

        assertEquals(ConnectorPathKind.ORTHOGONAL, layout.pathKind());
        assertEquals(sourceModule.elementId(), layout.sourceElementId());
        assertEquals(targetModule.elementId(), layout.targetElementId());
        assertTrue(layout.visible());
    }
}
