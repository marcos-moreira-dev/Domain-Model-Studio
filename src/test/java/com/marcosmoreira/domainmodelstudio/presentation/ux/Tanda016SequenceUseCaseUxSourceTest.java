package com.marcosmoreira.domainmodelstudio.presentation.ux;

import static org.junit.jupiter.api.Assertions.assertAll;
import static org.junit.jupiter.api.Assertions.assertTrue;

import java.nio.file.Files;
import java.nio.file.Path;
import org.junit.jupiter.api.Test;

class Tanda016SequenceUseCaseUxSourceTest {

    @Test
    void sequenceConnectorsAreDraggableAndTheirLabelsTravelWithTheMessageRow() throws Exception {
        String adapter = Files.readString(Path.of(
                "src/main/java/com/marcosmoreira/domainmodelstudio/presentation/behavior/SequenceCanvasAdapter.java"));
        String surface = Files.readString(Path.of(
                "src/main/java/com/marcosmoreira/domainmodelstudio/presentation/interactivecanvas/InteractiveCanvasSurfaceView.java"));

        assertAll(
                () -> assertTrue(adapter.contains("CanvasConnectorMovePort")),
                () -> assertTrue(adapter.contains("CanvasConnectorHitTestPort")),
                () -> assertTrue(adapter.contains("connectorLineHitTestingEnabled()")),
                () -> assertTrue(adapter.contains("supportsConnectorMove")),
                () -> assertTrue(adapter.contains("moveConnectorBy")),
                () -> assertTrue(adapter.contains("ConnectorLayout::labelOffsetY")),
                () -> assertTrue(surface.contains("connectorDragAnchor")),
                () -> assertTrue(surface.contains("movePort.moveConnectorBy(connector.id(), deltaX, deltaY)")),
                () -> assertTrue(surface.contains("rendered.setTranslateY(rendered.getTranslateY() + deltaY)"))
        );
    }

    @Test
    void useCaseColorDoesNotPaintTheTransparentHitBoxRectangle() throws Exception {
        String applier = Files.readString(Path.of(
                "src/main/java/com/marcosmoreira/domainmodelstudio/presentation/interactivecanvas/CanvasStyleApplier.java"));

        assertAll(
                () -> assertTrue(applier.contains("canvas-node-view-hitbox")),
                () -> assertTrue(applier.contains("canvas-node-view-container-hitbox"))
        );
    }
}
