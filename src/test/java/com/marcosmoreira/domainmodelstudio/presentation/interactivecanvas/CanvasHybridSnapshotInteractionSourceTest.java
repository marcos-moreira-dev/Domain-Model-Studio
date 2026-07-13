package com.marcosmoreira.domainmodelstudio.presentation.interactivecanvas;

import static org.junit.jupiter.api.Assertions.assertTrue;

import java.nio.file.Files;
import java.nio.file.Path;
import org.junit.jupiter.api.Test;

class CanvasHybridSnapshotInteractionSourceTest {

    @Test void deferredDragUsesLightweightGhostAndCommitsRealSceneOnRelease() throws Exception {
        String coordinator = read("CanvasNodeInteractionCoordinator.java");
        String ghost = read("CanvasNodeDragGhostLayer.java");
        assertTrue(coordinator.contains("nodeDragGhostLayer.show"));
        assertTrue(coordinator.contains("state.deferredCommit"));
        assertTrue(ghost.contains("new Ellipse"));
        assertTrue(ghost.contains("new Rectangle"));
        assertTrue(ghost.contains("0.20"));
    }

    @Test void settledZoomKeepsCurrentViewportInsteadOfRestoringAnOldAnchor() throws Exception {
        String coordinator = read("InteractiveCanvasRenderCoordinator.java");
        assertTrue(coordinator.contains("submitPlan(sequence, fullModel, false, true)"));
    }

    @Test void independentPreviewGroupsDoNotEraseEachOther() throws Exception {
        String connectors = read("CanvasConnectorDragPreviewLayer.java");
        assertTrue(connectors.contains("previewGroup"));
        assertTrue(connectors.contains("livePreviewLayer.getChildren().remove(previewGroup)"));
    }

    private static String read(String name) throws Exception {
        return Files.readString(Path.of(
                "src/main/java/com/marcosmoreira/domainmodelstudio/presentation/interactivecanvas/" + name));
    }
}
