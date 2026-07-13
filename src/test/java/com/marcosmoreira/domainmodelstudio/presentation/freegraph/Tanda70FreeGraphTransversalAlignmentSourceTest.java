package com.marcosmoreira.domainmodelstudio.presentation.freegraph;

import static org.junit.jupiter.api.Assertions.assertTrue;

import java.nio.file.Files;
import java.nio.file.Path;
import org.junit.jupiter.api.Test;

final class Tanda70FreeGraphTransversalAlignmentSourceTest {

    @Test
    void freeGraphConsumesSharedEmphasisAndOffersNeighborhoodFocus() throws Exception {
        String adapter = read("FreeGraphCanvasAdapter.java");
        String panel = read("FreeGraphStructurePanel.java");
        String viewModel = read("FreeGraphViewModel.java");
        assertTrue(adapter.contains("CanvasEmphasisPort"));
        assertTrue(adapter.contains("opacityForConnector"));
        assertTrue(panel.contains("Enfocar nodo seleccionado y adyacentes"));
        assertTrue(viewModel.contains("updateNeighborhoodFocus"));
    }

    private static String read(String name) throws Exception {
        return Files.readString(Path.of("src/main/java/com/marcosmoreira/domainmodelstudio/presentation/freegraph", name));
    }
}
