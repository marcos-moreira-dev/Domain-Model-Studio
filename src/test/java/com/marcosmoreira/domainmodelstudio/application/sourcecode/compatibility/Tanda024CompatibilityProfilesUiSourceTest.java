package com.marcosmoreira.domainmodelstudio.application.sourcecode.compatibility;

import static org.junit.jupiter.api.Assertions.assertFalse;
import static org.junit.jupiter.api.Assertions.assertTrue;

import java.nio.file.Files;
import java.nio.file.Path;

import org.junit.jupiter.api.Test;

class Tanda024CompatibilityProfilesUiSourceTest {

    @Test
    void previewShouldWirePerRootOverridesAndActionableNoticesIntoRealImportFlow() throws Exception {
        String dialog = Files.readString(Path.of(
                "src/main/java/com/marcosmoreira/domainmodelstudio/presentation/dialogs/SourceCodeImportPreviewDialog.java"));
        String pane = Files.readString(Path.of(
                "src/main/java/com/marcosmoreira/domainmodelstudio/presentation/dialogs/SourceCompatibilityProfilesPane.java"));
        String handler = Files.readString(Path.of(
                "src/main/java/com/marcosmoreira/domainmodelstudio/presentation/shell/commands/ImportCommandHandler.java"));
        String factory = Files.readString(Path.of(
                "src/main/java/com/marcosmoreira/domainmodelstudio/bootstrap/ApplicationServicesFactory.java"));

        assertTrue(dialog.contains("Perfiles y overrides"));
        assertTrue(pane.contains("Aplicar override"));
        assertTrue(pane.contains("Restaurar auto"));
        assertTrue(pane.contains("Avisos que requieren atención"));
        assertTrue(handler.contains("previewSourceCodeImportUseCase()::preview"));
        assertTrue(factory.contains("new PreviewSourceCodeImportUseCase("));
        assertTrue(factory.contains("compatibilityDetector"));
        assertTrue(factory.contains("loadCompatibilityCatalogUseCase"));
    }

    @Test
    void sourceImportPathShouldNotPolluteStatusBarWithPassiveProgressOrCancellationMessages() throws Exception {
        String handler = Files.readString(Path.of(
                "src/main/java/com/marcosmoreira/domainmodelstudio/presentation/shell/commands/ImportCommandHandler.java"));

        assertFalse(handler.contains("Importación de código fuente cancelada."));
        assertFalse(handler.contains("Importación de código fuente cancelada desde vista previa."));
        assertFalse(handler.contains("updateStatus(safeMessage)"));
        assertFalse(handler.contains("Abriendo editor UML Clases y preparando lienzo visual"));
        assertTrue(handler.contains("No se pudo importar código fuente:"));
        assertTrue(handler.contains("No se detectaron archivos Java/TypeScript/Python importables."));
    }
}
