package com.marcosmoreira.domainmodelstudio.presentation.interactivecanvas;

import static org.junit.jupiter.api.Assertions.assertFalse;
import static org.junit.jupiter.api.Assertions.assertTrue;

import java.nio.file.Files;
import java.nio.file.Path;
import org.junit.jupiter.api.Test;

class CanvasDragAutoScrollerScrollbarSourceTest {

    @Test
    void autoScrollListensOnCanvasContentNotOnScrollbars() throws Exception {
        String source = Files.readString(Path.of("src/main/java/com/marcosmoreira/"
                + "domainmodelstudio/presentation/interactivecanvas/CanvasDragAutoScroller.java"));

        assertTrue(source.contains("surface.workspaceRoot()"),
                "El autoscroll debe escuchar los gestos sobre el contenido, no sobre la ScrollPane.");
        assertFalse(source.contains("root.addEventFilter(MouseEvent.MOUSE_DRAGGED"),
                "Arrastrar una barra de scroll no debe activar el autoscroll.");
    }
}
