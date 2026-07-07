package com.marcosmoreira.domainmodelstudio.presentation.umlclass;

import static org.junit.jupiter.api.Assertions.assertFalse;
import static org.junit.jupiter.api.Assertions.assertTrue;

import java.nio.file.Files;
import java.nio.file.Path;
import org.junit.jupiter.api.Test;

class Tanda069PersistentSemanticLayoutSourceContractTest {

    @Test
    void perLevelMemoryTransitionsAndSelectiveInvalidationMustStayWired() throws Exception {
        String memory = Files.readString(Path.of(
                "src/main/java/com/marcosmoreira/domainmodelstudio/presentation/umlclass/UmlClassSemanticLayoutMemory.java"));
        String viewModel = Files.readString(Path.of(
                "src/main/java/com/marcosmoreira/domainmodelstudio/presentation/umlclass/UmlClassDiagramViewModel.java"));
        String center = Files.readString(Path.of(
                "src/main/java/com/marcosmoreira/domainmodelstudio/presentation/umlclass/UmlClassDiagramCenter.java"));
        String roadmap = Files.readString(Path.of("docs/tandas/TANDAS_067_071_ROADMAP_INTERACCION_ZOOM_LAYOUT.md"));

        assertTrue(memory.contains("layoutsByLevel"));
        assertTrue(memory.contains("transitionSource"));
        assertTrue(memory.contains("anchorAtCenter"));
        assertTrue(memory.contains("invalidateElement"));
        assertTrue(viewModel.contains("beginTransition(previousLevel, semanticZoomLevel())"));
        assertTrue(viewModel.contains("retainSemanticIds(currentDocument.modules(), currentDocument.classes())"));
        assertTrue(center.contains("AnimationTimer semanticZoomTransitionTimer"));
        assertTrue(center.contains("semanticLayoutTransitionActive()"));
        assertFalse(center.contains("reorganizeLayout()"));
        assertTrue(roadmap.contains("067–071 aplicadas"));
    }
}
