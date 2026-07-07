package com.marcosmoreira.domainmodelstudio.presentation.sidedock;

import static org.junit.jupiter.api.Assertions.assertTrue;

import java.io.IOException;
import java.nio.file.Files;
import java.nio.file.Path;

import org.junit.jupiter.api.Test;

/** Candado fuente para la Tanda 028: selección legible en listas/árboles del SideDock. */
class Tanda028SideDockSelectionContrastSourceTest {

    @Test
    void appLightImportsFinalSideDockSelectionContrastStylesheet() throws IOException {
        String css = Files.readString(Path.of("src/main/resources/css/app-light.css"));
        assertTrue(css.contains("sidedock-selection-contrast.css"));
        assertTrue(css.indexOf("sidedock-selection-contrast.css") > css.indexOf("interactive-canvas-selection-overrides.css"));
    }

    @Test
    void sideDockSelectedCellsUseReadableForeground() throws IOException {
        String css = Files.readString(Path.of("src/main/resources/css/sidedock-selection-contrast.css"));
        assertTrue(css.contains(".side-dock-module-frame .list-view .list-cell:filled:selected"));
        assertTrue(css.contains(".side-dock-module-frame .tree-view .tree-cell:filled:selected"));
        assertTrue(css.contains(".model-tree .tree-cell:filled:selected"));
        assertTrue(css.contains("-fx-background-color: -dms-accent"));
        assertTrue(css.contains("-fx-text-fill: white"));
        assertTrue(css.contains("-fx-fill: white"));
    }
}
