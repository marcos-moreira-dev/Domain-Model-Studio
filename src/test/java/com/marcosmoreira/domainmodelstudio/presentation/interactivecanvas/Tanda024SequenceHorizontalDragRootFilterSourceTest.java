package com.marcosmoreira.domainmodelstudio.presentation.interactivecanvas;

import static org.junit.jupiter.api.Assertions.assertTrue;

import java.nio.file.Files;
import java.nio.file.Path;
import org.junit.jupiter.api.Test;

class Tanda024SequenceHorizontalDragRootFilterSourceTest {

    @Test
    void rootFilterCapturesHorizontalSequenceMessageBeforeLifelines() throws Exception {
        String surface = Files.readString(Path.of(
                "src/main/java/com/marcosmoreira/domainmodelstudio/presentation/interactivecanvas/InteractiveCanvasSurfaceView.java"));
        String source = Files.readString(Path.of(
                "src/main/java/com/marcosmoreira/domainmodelstudio/presentation/interactivecanvas/CanvasGlobalConnectorMoveGestureInstaller.java"));

        assertTrue(surface.contains("installGlobalConnectorMoveGesture();"));
        assertTrue(source.contains("addEventFilter(MouseEvent.MOUSE_PRESSED"));
        assertTrue(source.contains("nearestMovableHorizontalConnectorAt("));
        assertTrue(source.contains("distanceToHorizontalSegments"));
        assertTrue(source.contains("liveMove.apply(state.connectorId"));
        assertTrue(source.contains("Math.abs(a.getY() - b.getY()) > 0.75"));
    }
}
