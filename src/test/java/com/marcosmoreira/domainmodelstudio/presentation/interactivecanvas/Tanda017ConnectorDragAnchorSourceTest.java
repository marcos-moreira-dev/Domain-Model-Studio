package com.marcosmoreira.domainmodelstudio.presentation.interactivecanvas;

import static org.junit.jupiter.api.Assertions.assertTrue;

import java.nio.file.Files;
import java.nio.file.Path;
import org.junit.jupiter.api.Test;

class Tanda017ConnectorDragAnchorSourceTest {

    @Test
    void interactiveCanvasSurfaceDeclaresConnectorDragAnchorUsedByConnectorMoveHandlers() throws Exception {
        String source = Files.readString(Path.of(
                "src/main/java/com/marcosmoreira/domainmodelstudio/presentation/interactivecanvas/InteractiveCanvasSurfaceView.java"));

        assertTrue(source.contains("private Point2D connectorDragAnchor;"));
        assertTrue(source.contains("connectorDragAnchor = canvasPoint"));
        assertTrue(source.contains("connectorDragAnchor = null"));
    }
}
