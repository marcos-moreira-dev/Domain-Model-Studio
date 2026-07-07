package com.marcosmoreira.domainmodelstudio.presentation.shell;

import static org.junit.jupiter.api.Assertions.assertTrue;

import java.io.IOException;
import java.nio.file.Files;
import java.nio.file.Path;
import org.junit.jupiter.api.Test;

/** Candado fuente para la Tanda 029: Exportar abiertos con modos de salida. */
class Tanda029BatchExportModesSourceTest {

    @Test
    void requestCarriesBatchExportModeWithoutBreakingLegacyConstructor() throws IOException {
        String request = Files.readString(Path.of("src/main/java/com/marcosmoreira/domainmodelstudio/application/batchexport/ClientBatchExportRequest.java"));
        assertTrue(request.contains("ClientBatchExportMode mode"));
        assertTrue(request.contains("ClientBatchExportMode.COMPLETE_PACKAGE"));
        assertTrue(request.contains("public ClientBatchExportRequest(String clientName, Path destinationRoot, List<OpenProjectExportItem> items)"));
    }

    @Test
    void exportOpenProjectsDialogOffersCleanDeliverablesAndTechnicalModes() throws IOException {
        String dialog = Files.readString(Path.of("src/main/java/com/marcosmoreira/domainmodelstudio/presentation/shell/ClientBatchExportOptionsDialog.java"));
        String mode = Files.readString(Path.of("src/main/java/com/marcosmoreira/domainmodelstudio/application/batchexport/ClientBatchExportMode.java"));
        assertTrue(dialog.contains("Exportar proyectos abiertos"));
        assertTrue(dialog.contains("ComboBox<ClientBatchExportMode>"));
        assertTrue(dialog.contains("FINAL_DELIVERABLES_FLAT"));
        assertTrue(dialog.contains("Seleccionar carpeta"));
        assertTrue(mode.contains("Solo entregables finales"));
        assertTrue(mode.contains("Entregables finales por carpeta"));
        assertTrue(mode.contains("Paquete completo"));
        assertTrue(mode.contains("Solo editables"));
    }

    @Test
    void fileSystemExporterSeparatesFlatDeliverablesFromCompletePackage() throws IOException {
        String exporter = Files.readString(Path.of("src/main/java/com/marcosmoreira/domainmodelstudio/infrastructure/batchexport/FileSystemClientBatchExporter.java"));
        assertTrue(exporter.contains("exportFinalDeliverables"));
        assertTrue(exporter.contains("exportCompletePackage"));
        assertTrue(exporter.contains("exportEditablesOnly"));
        assertTrue(exporter.contains("outputFolder.resolve(baseFileName + \".png\")"));
        assertTrue(exporter.contains("outputFolder.resolve(baseFileName + \".pdf\")"));
        assertTrue(exporter.contains("input/"));
        assertTrue(exporter.contains("editable/"));
    }
}
