package com.marcosmoreira.domainmodelstudio.application.visual;

import static org.junit.jupiter.api.Assertions.assertTrue;

import java.nio.file.Files;
import java.nio.file.Path;
import org.junit.jupiter.api.Test;

class Tanda054LayoutRoutingSourceContractTest {

    @Test
    void overlapRemovalAndOrthogonalRoutingMustBeWiredIntoRealGenerationPaths() throws Exception {
        String generator = Files.readString(Path.of(
                "src/main/java/com/marcosmoreira/domainmodelstudio/application/visual/DefaultVisualLayoutGenerator.java"));
        String service = Files.readString(Path.of(
                "src/main/java/com/marcosmoreira/domainmodelstudio/application/visual/VisualLayoutService.java"));
        String router = Files.readString(Path.of(
                "src/main/java/com/marcosmoreira/domainmodelstudio/application/layout/OrthogonalDiagramRoutingEngine.java"));

        assertTrue(generator.contains("UML_OVERLAP_REMOVAL.resolve"));
        assertTrue(service.contains("generatedConnectors(specification.connectors(), nodes)"));
        assertTrue(service.contains("umlClassRoutingService.route"));
        assertTrue(router.contains("candidatePlanner.bestRoute"));
    }
}
