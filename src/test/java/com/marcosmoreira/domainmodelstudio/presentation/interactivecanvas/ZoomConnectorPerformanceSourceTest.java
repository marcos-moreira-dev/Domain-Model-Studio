package com.marcosmoreira.domainmodelstudio.presentation.interactivecanvas;

import static org.junit.jupiter.api.Assertions.assertTrue;
import java.nio.file.Files;
import java.nio.file.Path;
import org.junit.jupiter.api.Test;

class ZoomConnectorPerformanceSourceTest {
    @Test void zoomDefersRematerializationAndOverviewSkipsConnectorOverlays() throws Exception {
        String viewport = read("CanvasViewportVirtualizationSupport.java");
        String surface = read("InteractiveCanvasSurfaceView.java");
        String render = read("InteractiveCanvasRenderCoordinator.java");
        assertTrue(viewport.contains("PauseTransition(Duration.millis(85))"));
        assertTrue(viewport.contains("viewportSettled.playFromStart()"));
        assertTrue(surface.contains("surface.zoomFactor() < 0.70"));
        assertTrue(render.contains("BATCH_POLICY.connectorBatchSize() / 3"));
    }
    private static String read(String name) throws Exception {
        return Files.readString(Path.of("src/main/java/com/marcosmoreira/domainmodelstudio/presentation/interactivecanvas/" + name));
    }
}
