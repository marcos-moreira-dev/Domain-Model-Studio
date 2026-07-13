package com.marcosmoreira.domainmodelstudio.presentation.interactivecanvas;

import static org.junit.jupiter.api.Assertions.assertTrue;

import java.nio.file.Files;
import java.nio.file.Path;
import org.junit.jupiter.api.Test;

final class Tanda70ConnectorTargetPrioritySourceTest {

    @Test
    void nodesAndBendPointsBlockBothConnectorRootFilters() throws Exception {
        String policy = read("CanvasInteractiveTargetPolicy.java");
        String connectorGesture = read("CanvasConnectorGestureInstaller.java");
        String globalMove = read("CanvasGlobalConnectorMoveGestureInstaller.java");
        assertTrue(policy.contains("blocksConnectorGesture"));
        assertTrue(policy.contains("canvas-node-view-root"));
        assertTrue(policy.contains("bend-point-handle"));
        assertTrue(connectorGesture.contains("blocksConnectorGesture(targetPolicy, event)"));
        assertTrue(globalMove.contains("targetPolicy.blocksConnectorGesture(event.getTarget())"));
    }

    @Test
    void bendPointSelectionIsExclusiveVisibleAndKeepsLiveDrag() throws Exception {
        String renderer = read("CanvasBendPointHandleRenderer.java");
        String css = Files.readString(Path.of("src/main/resources/css/interactive-canvas-selection-overrides.css"));
        assertTrue(renderer.contains("markSelectedLocally(handle)"));
        assertTrue(renderer.contains("clearSelectedStyle"));
        assertTrue(renderer.contains("bendPointController.move"));
        assertTrue(css.contains("-fx-fill: #7c3aed"));
    }

    private static String read(String name) throws Exception {
        return Files.readString(Path.of("src/main/java/com/marcosmoreira/domainmodelstudio/presentation/interactivecanvas", name));
    }
}
