package com.marcosmoreira.domainmodelstudio.presentation;

import static org.junit.jupiter.api.Assertions.assertTrue;

import java.nio.file.Files;
import java.nio.file.Path;
import org.junit.jupiter.api.Test;

class Tanda066VisualRegressionSourceContractTest {

    @Test
    void regressionSuiteKeepsZoomLayoutExportAndTransversalStylingProtected() throws Exception {
        String zoom = Files.readString(Path.of(
                "src/test/java/com/marcosmoreira/domainmodelstudio/application/visual/Tanda066SemanticZoomRegressionTest.java"));
        String scale = Files.readString(Path.of(
                "src/test/java/com/marcosmoreira/domainmodelstudio/application/visual/Tanda066UmlScaleRegressionTest.java"));
        String raster = Files.readString(Path.of(
                "src/test/java/com/marcosmoreira/domainmodelstudio/presentation/exportable/Tanda066RasterScaleRegressionTest.java"));
        String dialogSupport = Files.readString(Path.of(
                "src/main/java/com/marcosmoreira/domainmodelstudio/presentation/dialogs/DialogStyleSupport.java"));
        String preview = Files.readString(Path.of(
                "src/main/java/com/marcosmoreira/domainmodelstudio/presentation/dialogs/SourceCodeImportPreviewDialog.java"));
        String toolbar = Files.readString(Path.of(
                "src/main/java/com/marcosmoreira/domainmodelstudio/presentation/toolbar/ContextualToolbarView.java"));
        String contextualCss = Files.readString(Path.of(
                "src/main/resources/css/toolbar-contextual.css"));

        assertTrue(zoom.contains("fixture(10, 50)"));
        assertTrue(scale.contains("List.of(100, 250, 500)"));
        assertTrue(raster.contains("6314.0, 48898.0, 2.0"));
        assertTrue(dialogSupport.contains("/css/app-light.css"));
        assertTrue(preview.contains("DialogStyleSupport.applyApplicationTheme"));
        assertTrue(toolbar.contains("new Label(\"Aviso\")"));
        assertTrue(toolbar.contains("new Label(\"Crítico\")"));
        assertTrue(toolbar.contains("toolbar-inline-label"));
        assertTrue(contextualCss.contains(".uml-source-size-threshold-control .toolbar-inline-label"));
        assertTrue(contextualCss.contains("-fx-text-fill: #111111"));
    }
}
