package com.marcosmoreira.domainmodelstudio.application.visual;

import static org.junit.jupiter.api.Assertions.assertTrue;

import java.nio.file.Files;
import java.nio.file.Path;
import org.junit.jupiter.api.Test;

class Tanda071CrossingPortsSourceContractTest {

    @Test
    void globalCrossingOptimizationAndSemanticPortAssignmentMustStayWired() throws Exception {
        String local = Files.readString(Path.of(
                "src/main/java/com/marcosmoreira/domainmodelstudio/application/visual/UmlClassProfessionalLocalLayoutPolicy.java"));
        String crossing = Files.readString(Path.of(
                "src/main/java/com/marcosmoreira/domainmodelstudio/application/visual/UmlClassGlobalCrossingMinimizationPolicy.java"));
        String routing = Files.readString(Path.of(
                "src/main/java/com/marcosmoreira/domainmodelstudio/application/visual/UmlClassOrthogonalRoutingService.java"));
        String ports = Files.readString(Path.of(
                "src/main/java/com/marcosmoreira/domainmodelstudio/application/visual/UmlClassPortAssignmentPolicy.java"));
        String factory = Files.readString(Path.of(
                "src/main/java/com/marcosmoreira/domainmodelstudio/application/visual/VisualLayoutSpecificationFactory.java"));
        String roadmap = Files.readString(Path.of(
                "docs/tandas/TANDAS_067_071_ROADMAP_INTERACCION_ZOOM_LAYOUT.md"));

        assertTrue(local.contains("UmlClassGlobalCrossingMinimizationPolicy"));
        assertTrue(crossing.contains("weightedBarycenter"));
        assertTrue(crossing.contains("weightedMedian"));
        assertTrue(crossing.contains("transposeLocally"));
        assertTrue(crossing.contains("VisualLayoutCancellation.check()"));
        assertTrue(routing.contains("portAssignmentPolicy.assign"));
        assertTrue(ports.contains("hierarchyPenalty"));
        assertTrue(ports.contains("congestion"));
        assertTrue(ports.contains("VisualLayoutCancellation.check()"));
        assertTrue(factory.contains("relation.kind().name()"));
        assertTrue(roadmap.contains("067–071 aplicadas"));
    }
}
