package com.marcosmoreira.domainmodelstudio.presentation.dialogs;

import static org.junit.jupiter.api.Assertions.assertTrue;

import java.nio.file.Files;
import java.nio.file.Path;
import org.junit.jupiter.api.Test;

class Tanda061GuiConsistencySourceContractTest {

    @Test
    void dialogsTabsThresholdLabelsAndUmlViewLabelsUseTransversalPresentationContracts() throws Exception {
        String support = read("src/main/java/com/marcosmoreira/domainmodelstudio/presentation/dialogs/DialogStyleSupport.java");
        String preview = read("src/main/java/com/marcosmoreira/domainmodelstudio/presentation/dialogs/SourceCodeImportPreviewDialog.java");
        String tabsCss = read("src/main/resources/css/desktop-controls.css");
        String toolbarCss = read("src/main/resources/css/toolbar-contextual.css");
        String structure = read("src/main/java/com/marcosmoreira/domainmodelstudio/presentation/umlclass/UmlClassStructurePanel.java");

        assertTrue(support.contains("/css/app-light.css"));
        assertTrue(support.contains("dms-dialog-pane"));
        assertTrue(support.contains("getStylesheets().contains"));
        assertTrue(preview.contains("DialogStyleSupport.applyApplicationTheme(dialog)"));
        assertTrue(preview.contains("dms-styled-tab-pane"));
        assertTrue(tabsCss.contains(".dms-styled-tab-pane"));
        assertTrue(tabsCss.contains(".dms-dialog-pane"));
        assertTrue(toolbarCss.contains(".uml-source-size-threshold-control .toolbar-inline-label"));
        assertTrue(toolbarCss.contains("-fx-text-fill: #111111"));
        assertTrue(structure.contains("viewCombo.setConverter"));
        assertTrue(structure.contains("view.displayName()"));
    }

    private static String read(String path) throws Exception {
        return Files.readString(Path.of(path));
    }
}
