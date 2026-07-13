package com.marcosmoreira.domainmodelstudio.presentation.logicalbusinessgraph;

import static org.junit.jupiter.api.Assertions.assertTrue;

import java.nio.file.Files;
import java.nio.file.Path;
import org.junit.jupiter.api.Test;

class LogicalBusinessGraphNeighborhoodFocusSourceTest {

    @Test void sideDockExposesDirectNeighborhoodFocusAndRefreshesCanvas() throws Exception {
        String panel = read("src/main/java/com/marcosmoreira/domainmodelstudio/presentation/logicalbusinessgraph/LogicalBusinessGraphStructurePanel.java");
        assertTrue(panel.contains("Enfocar nodo seleccionado y adyacentes"));
        assertTrue(panel.contains("viewModel.updateNeighborhoodFocus"));
        assertTrue(panel.contains("refreshCanvas.run()"));
    }

    @Test void canvasUsesPurpleAdjacentRoleAndDimsUnrelatedElements() throws Exception {
        String adapter = read("src/main/java/com/marcosmoreira/domainmodelstudio/presentation/logicalbusinessgraph/LogicalBusinessGraphCanvasAdapter.java");
        String css = read("src/main/resources/css/logical-business-graph.css");
        String overview = read("src/main/java/com/marcosmoreira/domainmodelstudio/presentation/interactivecanvas/CanvasOverviewConnectorTileRenderer.java");
        assertTrue(adapter.contains("CanvasEmphasisPort"));
        assertTrue(adapter.contains("neighborhoodNodeOpacity"));
        assertTrue(adapter.contains("neighborhoodEdgeOpacity"));
        assertTrue(adapter.contains("neighborhoodNodeEmphasis"));
        assertTrue(css.contains("interactive-canvas-node-emphasis-primary"));
        assertTrue(css.contains("interactive-canvas-node-emphasis-adjacent"));
        assertTrue(css.contains("#8b5cf6"));
        assertTrue(overview.contains("emphasisPort.opacityForConnector"));
    }

    private static String read(String path) throws Exception { return Files.readString(Path.of(path)); }
}
