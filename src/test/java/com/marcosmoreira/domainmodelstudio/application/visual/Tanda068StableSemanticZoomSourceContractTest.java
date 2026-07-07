package com.marcosmoreira.domainmodelstudio.application.visual;

import static org.junit.jupiter.api.Assertions.assertTrue;

import java.nio.file.Files;
import java.nio.file.Path;
import org.junit.jupiter.api.Test;

class Tanda068StableSemanticZoomSourceContractTest {

    @Test
    void stableTopologyManualExpansionAndExplicitCoverageShouldStayWired() throws Exception {
        String projection = Files.readString(Path.of("src/main/java/com/marcosmoreira/domainmodelstudio/application/visual/UmlClassMultiLevelProjectionPolicy.java"));
        String filter = Files.readString(Path.of("src/main/java/com/marcosmoreira/domainmodelstudio/presentation/umlclass/UmlClassDiagramFilterEngine.java"));
        String coverage = Files.readString(Path.of("src/main/java/com/marcosmoreira/domainmodelstudio/presentation/umlclass/UmlClassViewCoverageSnapshot.java"));
        String roadmap = Files.readString(Path.of("docs/tandas/TANDAS_067_071_ROADMAP_INTERACCION_ZOOM_LAYOUT.md"));

        assertTrue(projection.contains("manuallyExpandedModuleIds"));
        assertTrue(projection.contains("!expandedOverrides.contains(id)"));
        assertTrue(filter.contains("moduleTopology.retainTopology"));
        assertTrue(coverage.contains("individuales"));
        assertTrue(coverage.contains("resumidas en"));
        assertTrue(roadmap.contains("Estado de implementación — aplicada"));
    }
}
