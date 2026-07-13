package com.marcosmoreira.domainmodelstudio.presentation.interactivecanvas;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertFalse;
import static org.junit.jupiter.api.Assertions.assertTrue;

import java.nio.charset.StandardCharsets;
import java.nio.file.Files;
import java.nio.file.Path;
import org.junit.jupiter.api.Test;

class CanvasDragAutoScrollerSourceTest {
    private static final Path SOURCE = Path.of(
            "src/main/java/com/marcosmoreira/domainmodelstudio/presentation/interactivecanvas/CanvasDragAutoScroller.java");

    @Test
    void installsOneTransversalNonConsumingDragFilterAndGrowsOnlyAtThePositiveLimit() throws Exception {
        String source = Files.readString(SOURCE, StandardCharsets.UTF_8);

        assertTrue(source.contains("addEventFilter(MouseEvent.MOUSE_DRAGGED"));
        assertTrue(source.contains("event.isPrimaryButtonDown()"));
        assertTrue(source.contains("scrollPane.getHvalue() >= 0.985"));
        assertTrue(source.contains("scrollPane.getVvalue() >= 0.985"));
        assertFalse(source.contains("event.consume()"));
    }

    @Test
    void edgeIntentIsIdleAtTheCenterAndAcceleratesTowardBothEdges() {
        assertEquals(0.0, CanvasDragAutoScroller.edgeIntent(250.0, 500.0));
        assertTrue(CanvasDragAutoScroller.edgeIntent(10.0, 500.0) < 0.0);
        assertTrue(CanvasDragAutoScroller.edgeIntent(490.0, 500.0) > 0.0);
    }
}
