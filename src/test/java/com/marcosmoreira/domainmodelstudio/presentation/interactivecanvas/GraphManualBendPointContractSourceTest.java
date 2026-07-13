package com.marcosmoreira.domainmodelstudio.presentation.interactivecanvas;

import static org.junit.jupiter.api.Assertions.assertFalse;
import static org.junit.jupiter.api.Assertions.assertTrue;

import java.nio.file.Files;
import java.nio.file.Path;
import org.junit.jupiter.api.Test;

/** Protege la separación entre nodos del grafo, routing automático y puntos manuales. */
class GraphManualBendPointContractSourceTest {

    @Test void logicalGraphSupportsExplicitCreateMoveSelectAndRemove() throws Exception {
        String adapter = read("presentation/logicalbusinessgraph/LogicalBusinessGraphCanvasAdapter.java");
        String gestures = read("presentation/interactivecanvas/CanvasConnectorGestureInstaller.java");
        assertTrue(adapter.contains("viewModel.addConnectorBendPoint"));
        assertTrue(adapter.contains("viewModel.moveConnectorBendPointTo"));
        assertTrue(adapter.contains("viewModel.removeConnectorBendPoint"));
        assertTrue(adapter.contains("public boolean supportsBendPoints()"));
        assertTrue(adapter.contains("return true;"));
        assertFalse(adapter.contains("No-op intencional"));
        assertTrue(gestures.contains("event.getClickCount() >= 2"));
        assertTrue(gestures.contains("else if (interactionProfile.supportsConnectorSelection())"),
                "Un clic selecciona y el doble clic crea el punto sin duplicar condiciones.");
    }

    @Test void automaticGraphRoutingDoesNotPersistEditablePoints() throws Exception {
        String routing = read("application/visual/GraphConnectorRoutingPolicy.java");
        String renderer = read("presentation/interactivecanvas/CanvasBendPointHandleRenderer.java");
        assertTrue(routing.contains("ConnectorPathKind.STRAIGHT, List.of()"));
        assertTrue(routing.contains("normalizeLegacyAutomaticRoutes"));
        assertTrue(renderer.contains("pointSelected(connectorId, index, model)"));
        assertTrue(renderer.contains("bendPointVisible(connector, model)"));
    }

    private static String read(String relative) throws Exception {
        return Files.readString(Path.of("src/main/java/com/marcosmoreira/domainmodelstudio/" + relative));
    }
}
