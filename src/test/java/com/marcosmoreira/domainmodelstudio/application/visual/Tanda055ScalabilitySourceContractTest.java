package com.marcosmoreira.domainmodelstudio.application.visual;

import static org.junit.jupiter.api.Assertions.assertTrue;

import java.nio.file.Files;
import java.nio.file.Path;
import org.junit.jupiter.api.Test;

class Tanda055ScalabilitySourceContractTest {

    @Test
    void scalablePackingSpatialIndexAndRoutingReuseMustStayWiredIntoRealPaths() throws Exception {
        String layoutPolicy = Files.readString(Path.of(
                "src/main/java/com/marcosmoreira/domainmodelstudio/application/visual/UmlClassLayoutPolicy.java"));
        String generator = Files.readString(Path.of(
                "src/main/java/com/marcosmoreira/domainmodelstudio/application/visual/DefaultVisualLayoutGenerator.java"));
        String overlap = Files.readString(Path.of(
                "src/main/java/com/marcosmoreira/domainmodelstudio/application/visual/UmlClassOverlapRemovalPolicy.java"));
        String hierarchy = Files.readString(Path.of(
                "src/main/java/com/marcosmoreira/domainmodelstudio/application/visual/UmlClassHierarchicalLayoutPolicy.java"));
        String service = Files.readString(Path.of(
                "src/main/java/com/marcosmoreira/domainmodelstudio/application/visual/VisualLayoutService.java"));
        String batch = Files.readString(Path.of(
                "src/main/java/com/marcosmoreira/domainmodelstudio/application/visual/VisualLayoutBatchGenerator.java"));

        assertTrue(layoutPolicy.contains("UmlClassSubgraphPackingPolicy"));
        assertTrue(layoutPolicy.contains("placementByClassId"));
        assertTrue(generator.contains("hasPackedCoordinates"));
        assertTrue(overlap.contains("SpatialIndex"));
        assertTrue(hierarchy.contains("FenwickTree"));
        assertTrue(hierarchy.contains("ReferenceIndex.from(edges)"));
        assertTrue(service.contains("UmlClassRoutingContext routingContext"));
        assertTrue(batch.contains("umlRouting.prepare(nodes, safe)"));
        assertTrue(batch.contains("graphRoutes.get(reference.layoutId())"));
    }
}
