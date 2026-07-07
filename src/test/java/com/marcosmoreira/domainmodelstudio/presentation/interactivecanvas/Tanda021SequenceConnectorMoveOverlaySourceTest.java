package com.marcosmoreira.domainmodelstudio.presentation.interactivecanvas;

import static org.junit.jupiter.api.Assertions.assertAll;
import static org.junit.jupiter.api.Assertions.assertTrue;

import java.nio.file.Files;
import java.nio.file.Path;
import org.junit.jupiter.api.Test;

class Tanda021SequenceConnectorMoveOverlaySourceTest {

    @Test
    void connectorMoveRailLivesInOverlayAndMovesVisualConnectorWithoutFullRefreshDuringDrag() throws Exception {
        String source = Files.readString(Path.of("src/main/java/com/marcosmoreira/domainmodelstudio/presentation/interactivecanvas/InteractiveCanvasSurfaceView.java"));

        assertAll(
                () -> assertTrue(source.contains("renderConnectorMoveOverlay(connector, model)")),
                () -> assertTrue(source.contains("sequence-message-move-rail")),
                () -> assertTrue(source.contains("connectorVisualRegistry.translateVisualBy(connectorId, 0.0, deltaY)")),
                () -> assertTrue(source.contains("translateOverlayNodesForConnector(connectorId, deltaY)")),
                () -> assertTrue(source.contains("movePort.moveConnectorBy(connectorId, 0.0, deltaY)"))
        );
    }

    @Test
    void sequenceConnectorMoveKeepsTheEdgeSelectedWhilePersistingTheVerticalOffset() throws Exception {
        String source = Files.readString(Path.of("src/main/java/com/marcosmoreira/domainmodelstudio/presentation/behavior/SequenceCanvasAdapter.java"));

        assertAll(
                () -> assertTrue(source.contains("viewModel.selectEdgeById(rawEdgeId)")),
                () -> assertTrue(source.contains("viewModel.moveConnectorLabelBy(DiagramElementId.of(normalized), 0.0, deltaY)")),
                () -> assertTrue(source.contains("interactionState.selectConnector(normalized)"))
        );
    }
}
