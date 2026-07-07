package com.marcosmoreira.domainmodelstudio.presentation.shell;

import static org.junit.jupiter.api.Assertions.assertTrue;

import java.nio.file.Files;
import java.nio.file.Path;
import org.junit.jupiter.api.Test;

class Tanda030BatchExportUxSourceTest {

    @Test
    void batchExportDialogExposesCheckboxesForTechnicalOptions() throws Exception {
        String source = Files.readString(Path.of("src/main/java/com/marcosmoreira/domainmodelstudio/presentation/shell/ClientBatchExportOptionsDialog.java"));

        assertTrue(source.contains("CheckBox includeSvg"));
        assertTrue(source.contains("Incluir SVG editable"));
        assertTrue(source.contains("Incluir Markdown"));
        assertTrue(source.contains("Abrir carpeta al terminar"));
    }

    @Test
    void batchExportUsesBackgroundTaskToAvoidFrozenShell() throws Exception {
        String source = Files.readString(Path.of("src/main/java/com/marcosmoreira/domainmodelstudio/presentation/shell/ClientBatchExportCoordinator.java"));

        assertTrue(source.contains("Task<ClientBatchExportResult>"));
        assertTrue(source.contains("new Thread(task, \"dms-client-batch-export\")"));
        assertTrue(source.contains("exportPendingPngSnapshotsGradually"));
    }
}
