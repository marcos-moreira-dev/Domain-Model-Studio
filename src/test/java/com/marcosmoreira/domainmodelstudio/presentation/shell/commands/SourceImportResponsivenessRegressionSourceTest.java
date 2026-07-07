package com.marcosmoreira.domainmodelstudio.presentation.shell.commands;

import static org.junit.jupiter.api.Assertions.assertTrue;

import java.nio.file.Files;
import java.nio.file.Path;
import org.junit.jupiter.api.Test;

class SourceImportResponsivenessRegressionSourceTest {

    @Test
    void previewMustBeBoundedCancelableAndOwnedByTheActiveWindow() throws Exception {
        String coordinator = read("src/main/java/com/marcosmoreira/domainmodelstudio/presentation/shell/commands/SourceCodeImportAsyncCoordinator.java");
        String dialog = read("src/main/java/com/marcosmoreira/domainmodelstudio/presentation/dialogs/OperationProgressDialog.java");

        assertTrue(coordinator.contains("runPreviewWithHeartbeat"));
        assertTrue(coordinator.contains("PREVIEW_TIMEOUT_SECONDS"));
        assertTrue(coordinator.contains("Executors.newCachedThreadPool"));
        assertTrue(coordinator.contains("activeOwner()"));
        assertTrue(dialog.contains("owner.showingProperty().addListener"));
        assertTrue(dialog.contains("task.cancel(true)"));
        assertTrue(dialog.contains("dialog.hide()"));
    }

    @Test
    void largePreviewMustAvoidDuplicateDeepParseAndPythonMustAvoidOneProcessPerFile() throws Exception {
        String preview = read("src/main/java/com/marcosmoreira/domainmodelstudio/application/sourcecode/PreviewSourceCodeImportUseCase.java");
        String policy = read("src/main/java/com/marcosmoreira/domainmodelstudio/application/sourcecode/preview/SourceCodePreviewAnalysisPolicy.java");
        String python = read("src/main/java/com/marcosmoreira/domainmodelstudio/infrastructure/sourcecode/python/PythonEngineContractSourceCodeParserAdapter.java");
        String engine = read("src/main/java/com/marcosmoreira/domainmodelstudio/infrastructure/sourcecode/python/ExternalPythonAnalysisEngine.java");

        assertTrue(preview.contains("previewAnalysisPolicy.decide(scan)"));
        assertTrue(policy.contains("maxPythonDeepPreviewFiles"));
        assertTrue(policy.contains("El análisis completo se ejecutará una sola vez"));
        assertTrue(python.contains("SourceCodeIncrementalParsingScope.PARTITION"));
        assertTrue(engine.contains("cachedRuntime"));
        assertTrue(engine.contains("locateAndCacheRuntime"));
    }

    private static String read(String path) throws Exception {
        return Files.readString(Path.of(path));
    }
}
