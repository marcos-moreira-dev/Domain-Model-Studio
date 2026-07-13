package com.marcosmoreira.domainmodelstudio.presentation.interactivecanvas;

import static org.junit.jupiter.api.Assertions.assertFalse;
import static org.junit.jupiter.api.Assertions.assertTrue;

import java.nio.file.Files;
import java.nio.file.Path;
import org.junit.jupiter.api.Test;

class RelationshipCreationWorkflowSourceTest {

    @Test
    void canvasRoutesNodeClicksAndEscapeThroughRelationshipPort() throws Exception {
        String coordinator = Files.readString(Path.of(
                "src/main/java/com/marcosmoreira/domainmodelstudio/presentation/interactivecanvas/CanvasNodeInteractionCoordinator.java"));
        String keyboard = Files.readString(Path.of(
                "src/main/java/com/marcosmoreira/domainmodelstudio/presentation/interactivecanvas/CanvasKeyboardShortcutInstaller.java"));
        assertTrue(coordinator.contains("CanvasRelationshipCreationPort"));
        assertTrue(coordinator.contains("handleRelationshipNodeClick"));
        assertTrue(keyboard.contains("KeyCode.ESCAPE"));
        assertTrue(keyboard.contains("cancelRelationshipCreation"));
    }

    @Test
    void toolbarPathsDoNotChooseFirstDifferentTarget() throws Exception {
        String behavior = Files.readString(Path.of(
                "src/main/java/com/marcosmoreira/domainmodelstudio/presentation/behavior/BehaviorDiagramViewModel.java"));
        String architecture = Files.readString(Path.of(
                "src/main/java/com/marcosmoreira/domainmodelstudio/presentation/architecture/ArchitectureDiagramViewModel.java"));
        assertTrue(behavior.contains("pendingEdgeSourceNodeId"));
        assertTrue(architecture.contains("pendingEdgeSourceNodeId"));
        assertFalse(methodBlock(behavior, "public void addEdge", "public boolean edgeCreationActive").contains("firstDifferentNode"));
        assertFalse(methodBlock(architecture, "public void addEdge", "public boolean edgeCreationActive").contains("firstDifferentNode"));
    }

    private static String methodBlock(String source, String startMarker, String endMarker) {
        return source.substring(source.indexOf(startMarker), source.indexOf(endMarker));
    }
}
