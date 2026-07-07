package com.marcosmoreira.domainmodelstudio.presentation.shell;

import static org.junit.jupiter.api.Assertions.assertTrue;

import java.nio.file.Files;
import java.nio.file.Path;
import org.junit.jupiter.api.Test;

class Tanda031BatchExportCancellationSourceTest {

    @Test
    void progressDialogUnbindsProgressBeforeManualUpdateAndSupportsCancellationFlag() throws Exception {
        String source = Files.readString(Path.of(
                "src/main/java/com/marcosmoreira/domainmodelstudio/presentation/shell/ClientBatchExportProgressDialog.java"));

        assertTrue(source.contains("progressIndicator.progressProperty().isBound()"));
        assertTrue(source.contains("progressIndicator.progressProperty().unbind()"));
        assertTrue(source.contains("cancellationRequested"));
        assertTrue(source.contains("requestCancellation()"));
    }

    @Test
    void pngPhaseChecksCancellationBeforeContinuing() throws Exception {
        String source = Files.readString(Path.of(
                "src/main/java/com/marcosmoreira/domainmodelstudio/presentation/shell/ClientBatchExportCoordinator.java"));

        assertTrue(source.contains("progressDialog.cancellationRequested()"));
        assertTrue(source.contains("cancelExport(originalActiveTabId, progressDialog)"));
        assertTrue(source.contains("result.manifestFile() == null || !Files.exists(result.manifestFile())"));
    }

    @Test
    void finalDeliverablesDoNotGenerateMarkdownIndexByDefault() throws Exception {
        String dialog = Files.readString(Path.of(
                "src/main/java/com/marcosmoreira/domainmodelstudio/presentation/shell/ClientBatchExportOptionsDialog.java"));
        String exporter = Files.readString(Path.of(
                "src/main/java/com/marcosmoreira/domainmodelstudio/infrastructure/batchexport/FileSystemClientBatchExporter.java"));

        assertTrue(dialog.contains("generateIndex.setSelected(technical)"));
        assertTrue(exporter.contains("if (request.generateReadmeIndex())"));
        assertTrue(exporter.contains("MANIFEST_EXPORTACION.md"));
    }
}
