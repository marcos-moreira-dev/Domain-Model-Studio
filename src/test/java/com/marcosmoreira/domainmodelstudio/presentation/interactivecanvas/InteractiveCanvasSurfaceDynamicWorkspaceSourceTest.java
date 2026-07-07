package com.marcosmoreira.domainmodelstudio.presentation.interactivecanvas;

import static org.junit.jupiter.api.Assertions.assertTrue;

import java.io.IOException;
import java.nio.charset.StandardCharsets;
import java.nio.file.Files;
import java.nio.file.Path;
import org.junit.jupiter.api.Test;

class InteractiveCanvasSurfaceDynamicWorkspaceSourceTest {

    @Test
    void refreshExpandsWorkspaceFromSemanticContentBoundsBeforeRendering() throws IOException {
        String viewportSupport = Files.readString(Path.of(
                "src/main/java/com/marcosmoreira/domainmodelstudio/presentation/interactivecanvas/CanvasViewportVirtualizationSupport.java"
        ), StandardCharsets.UTF_8);
        String coordinator = Files.readString(Path.of(
                "src/main/java/com/marcosmoreira/domainmodelstudio/presentation/interactivecanvas/InteractiveCanvasRenderCoordinator.java"
        ), StandardCharsets.UTF_8);

        assertTrue(coordinator.contains("surface.ensureWorkspaceContains(owner.semanticContentBounds())"));
        assertTrue(viewportSupport.contains("surface.config().contentOriginX() + bounds.x()"));
        assertTrue(viewportSupport.contains("surface.config().contentOriginY() + bounds.y()"));
    }
}
