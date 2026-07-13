package com.marcosmoreira.domainmodelstudio.presentation.interactivecanvas;

import static org.junit.jupiter.api.Assertions.*;
import java.nio.file.Files;
import java.nio.file.Path;
import org.junit.jupiter.api.Test;

class AtomicMultiSelectionMoveSourceTest {
    @Test void freeGraphAndScreenFlowCommitASelectionInOneBatch() throws Exception {
        String freeGraph = read("presentation/freegraph/FreeGraphCanvasAdapter.java");
        String screenFlow = read("presentation/screenflow/ScreenFlowCanvasAdapter.java");
        String layout = Files.readString(Path.of("src/main/java/com/marcosmoreira/domainmodelstudio/domain/layout/DiagramLayout.java"));
        assertTrue(freeGraph.contains("viewModel.moveNodesBy(layoutIds, deltaX, deltaY)"));
        assertTrue(screenFlow.contains("viewModel.moveScreensBy"));
        assertTrue(layout.contains("DiagramLayout moveNodesBy"));
        assertFalse(screenFlow.contains("layoutForNode(nodeId).ifPresent(layout -> moveNode"));
    }
    private static String read(String relative) throws Exception {
        return Files.readString(Path.of("src/main/java/com/marcosmoreira/domainmodelstudio/" + relative));
    }
}
