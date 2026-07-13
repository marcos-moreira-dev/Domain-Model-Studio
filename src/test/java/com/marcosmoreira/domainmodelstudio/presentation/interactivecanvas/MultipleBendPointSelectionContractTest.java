package com.marcosmoreira.domainmodelstudio.presentation.interactivecanvas;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertTrue;

import java.io.IOException;
import java.nio.file.Files;
import java.nio.file.Path;
import java.util.Set;
import org.junit.jupiter.api.Test;

/** Contrato transversal para selección rectangular de puntos intermedios. */
class MultipleBendPointSelectionContractTest {

    @Test
    void selectionKeepsSeveralBendPointsTogetherWithNodesAndConnectors() {
        SelectedBendPoint first = new SelectedBendPoint("r1", 0);
        SelectedBendPoint second = new SelectedBendPoint("r1", 2);
        InteractiveCanvasSelection selection = InteractiveCanvasSelection.of(
                Set.of("class-a"), Set.of("r1"), Set.of(first, second));

        assertEquals(Set.of(first, second), selection.selectedBendPoints());
        assertTrue(selection.selectedNodeIds().contains("class-a"));
        assertTrue(selection.selectedConnectorIds().contains("r1"));
        assertTrue(selection.selectedBendPoint().isPresent(),
                "La vista de compatibilidad individual debe seguir disponible.");
    }

    @Test
    void interactionStatePreservesAreaBendPointSelection() {
        CanvasAdapterInteractionState state = new CanvasAdapterInteractionState();
        Set<SelectedBendPoint> points = Set.of(
                new SelectedBendPoint("r1", 0), new SelectedBendPoint("r2", 1));

        state.selectNodesConnectorsAndBendPoints(Set.of("n1"), Set.of("r1", "r2"), points);

        assertEquals(points, state.selectedBendPoints());
        assertTrue(state.shouldPreserveManualBendPointSelection());
    }

    @Test
    void umlAreaSelectionAndDragUseTheSameBendPointSet() throws IOException {
        String adapter = Files.readString(Path.of(
                "src/main/java/com/marcosmoreira/domainmodelstudio/presentation/umlclass/UmlClassCanvasAdapter.java"));
        String handles = Files.readString(Path.of(
                "src/main/java/com/marcosmoreira/domainmodelstudio/presentation/interactivecanvas/CanvasBendPointHandleRenderer.java"));
        String coordinator = Files.readString(Path.of(
                "src/main/java/com/marcosmoreira/domainmodelstudio/presentation/interactivecanvas/CanvasNodeInteractionCoordinator.java"));

        assertTrue(adapter.contains("collectBendPointsInside"));
        assertTrue(adapter.contains("bendPointEditor.snapshot(bendPoints)"));
        assertTrue(handles.contains("adapter.moveSelectedNodesBy(deltaX, deltaY)"));
        assertTrue(coordinator.contains("!selection.selectedBendPoints().isEmpty()"));
    }
}
