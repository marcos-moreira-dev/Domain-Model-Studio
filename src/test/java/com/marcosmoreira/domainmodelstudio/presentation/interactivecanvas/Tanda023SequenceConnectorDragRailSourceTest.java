package com.marcosmoreira.domainmodelstudio.presentation.interactivecanvas;

import static org.junit.jupiter.api.Assertions.assertFalse;
import static org.junit.jupiter.api.Assertions.assertTrue;

import java.nio.file.Files;
import java.nio.file.Path;
import org.junit.jupiter.api.Test;

class Tanda023SequenceConnectorDragRailSourceTest {

    @Test
    void sequenceMoveRailDoesNotRefreshOnMousePressedBecauseThatCancelsDragEvents() throws Exception {
        String source = Files.readString(Path.of("src/main/java/com/marcosmoreira/domainmodelstudio/presentation/interactivecanvas/InteractiveCanvasSurfaceView.java"));
        int railMethod = source.indexOf("private Node renderConnectorMoveOverlay");
        int liveMoveMethod = source.indexOf("private void applyLiveConnectorMove");
        String railBlock = source.substring(railMethod, liveMoveMethod);

        assertTrue(railBlock.contains("rail.setOnMousePressed"));
        assertTrue(railBlock.contains("connectorDragAnchor = canvasPoint"));
        assertTrue(railBlock.contains("rail.setOnMouseDragged"));
        assertTrue(railBlock.contains("applyLiveConnectorMove"));
        assertFalse(railBlock.contains("refreshPreservingViewport();"),
                "El rail invisible de UML Secuencia no debe reconstruir el canvas en mouse pressed; si lo hace, se pierde el drag horizontal.");
    }
}
