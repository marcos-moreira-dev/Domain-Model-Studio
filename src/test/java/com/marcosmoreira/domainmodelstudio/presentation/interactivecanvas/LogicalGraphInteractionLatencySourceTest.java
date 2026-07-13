package com.marcosmoreira.domainmodelstudio.presentation.interactivecanvas;

import static org.junit.jupiter.api.Assertions.assertFalse;
import static org.junit.jupiter.api.Assertions.assertTrue;

import java.nio.file.Files;
import java.nio.file.Path;
import org.junit.jupiter.api.Test;

class LogicalGraphInteractionLatencySourceTest {

    @Test void selectionUpdatesSideDockStylesWithoutRebuildingAllAccordions() throws Exception {
        String source = read("presentation/logicalbusinessgraph/LogicalBusinessGraphAccordionTabs.java");
        assertTrue(source.contains("selectedNodeProperty().addListener((observable, previous, current) -> updateNodeSelectionStyles())"));
        assertTrue(source.contains("nodeButtons.forEach"));
        assertFalse(source.contains("selectedNodeProperty().addListener((observable, previous, current) -> refreshNodeSections())"));
    }

    @Test void dragPreviewReusesPolylineInstancesAndCachedAdjacencyDuringGesture() throws Exception {
        String source = read("presentation/interactivecanvas/CanvasConnectorDragPreviewLayer.java");
        assertTrue(source.contains("previewByConnectorId"));
        assertTrue(source.contains("activeAffectedConnectors"));
        assertTrue(source.contains("line.getPoints().clear()"));
    }

    private static String read(String relative) throws Exception {
        return Files.readString(Path.of("src/main/java/com/marcosmoreira/domainmodelstudio/" + relative));
    }
}
