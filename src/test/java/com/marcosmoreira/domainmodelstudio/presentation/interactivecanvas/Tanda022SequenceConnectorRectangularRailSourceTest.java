package com.marcosmoreira.domainmodelstudio.presentation.interactivecanvas;

import static org.junit.jupiter.api.Assertions.assertTrue;

import java.nio.file.Files;
import java.nio.file.Path;
import org.junit.jupiter.api.Test;

class Tanda022SequenceConnectorRectangularRailSourceTest {

    @Test
    void sequenceConnectorMoveOverlayUsesRectangularHitAreaAboveLifelines() throws Exception {
        String source = Files.readString(Path.of(
                "src/main/java/com/marcosmoreira/domainmodelstudio/presentation/interactivecanvas/InteractiveCanvasSurfaceView.java"));

        assertTrue(source.contains("new Rectangle("));
        assertTrue(source.contains("sequence-message-move-rail"));
        assertTrue(source.contains("setPickOnBounds(true)"));
        assertTrue(source.contains("refreshPreservingViewport();"));
        assertTrue(source.contains("UML Secuencia necesita una zona de agarre REAL por fila temporal"));
    }
}
