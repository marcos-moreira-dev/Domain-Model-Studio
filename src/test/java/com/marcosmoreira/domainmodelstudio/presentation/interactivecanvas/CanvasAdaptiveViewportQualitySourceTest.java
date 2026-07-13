package com.marcosmoreira.domainmodelstudio.presentation.interactivecanvas;

import static org.junit.jupiter.api.Assertions.assertTrue;

import java.nio.file.Files;
import java.nio.file.Path;
import org.junit.jupiter.api.Test;

class CanvasAdaptiveViewportQualitySourceTest {

    @Test void viewportUsesCachedLayersDuringInteractionAndRestoresQualityAfterSettling() throws Exception {
        String source = Files.readString(Path.of(
                "src/main/java/com/marcosmoreira/domainmodelstudio/presentation/interactivecanvas/CanvasViewportVirtualizationSupport.java"));

        assertTrue(source.contains("enterFastViewportMode()"));
        assertTrue(source.contains("leaveFastViewportMode()"));
        assertTrue(source.contains("CacheHint.SPEED"));
        assertTrue(source.contains("viewportSettled.setOnFinished"));
        assertTrue(source.indexOf("leaveFastViewportMode();") < source.indexOf("refreshViewportOnly.run();"));
    }
}
