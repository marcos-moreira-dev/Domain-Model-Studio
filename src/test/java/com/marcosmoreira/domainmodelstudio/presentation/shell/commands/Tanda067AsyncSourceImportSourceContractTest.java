package com.marcosmoreira.domainmodelstudio.presentation.shell.commands;

import static org.junit.jupiter.api.Assertions.assertFalse;
import static org.junit.jupiter.api.Assertions.assertTrue;

import java.nio.charset.StandardCharsets;
import java.nio.file.Files;
import java.nio.file.Path;
import org.junit.jupiter.api.Test;

/** Guardarraíl de la Tanda 067: trabajo pesado fuera de JavaFX y progreso cancelable. */
class Tanda067AsyncSourceImportSourceContractTest {

    private static final Path MAIN = Path.of("src/main/java/com/marcosmoreira/domainmodelstudio");

    @Test
    void sourceImportShouldUseDedicatedWorkerStructuredProgressAndPrecomputedLayout() throws Exception {
        String coordinator = read("presentation/shell/commands/SourceCodeImportAsyncCoordinator.java");
        String preparer = read("application/umlclass/SourceCodeUmlWorkspacePreparer.java");

        assertTrue(coordinator.contains("Executors.newSingleThreadExecutor"));
        assertTrue(coordinator.contains("AtomicReference<Task<?>>"));
        assertTrue(coordinator.contains("OperationProgressDialog"));
        assertTrue(coordinator.contains("generateDetailed(request, ignored -> { }, this::report)"));
        assertTrue(coordinator.contains("workspacePreparer.prepare"));
        assertTrue(coordinator.contains("openSourceProjectInNewTab"));
        assertTrue(preparer.contains("ensureVisualLayout(project)"));
        assertTrue(preparer.contains("SourceCodeImportStage.CALCULATING_LAYOUT"));
    }

    @Test
    void importHandlerShouldDelegateInsteadOfCreatingRawBackgroundThread() throws Exception {
        String handler = read("presentation/shell/commands/ImportCommandHandler.java");

        assertTrue(handler.contains("sourceCodeImportAsyncCoordinator.previewAndImport"));
        assertFalse(handler.contains("new Thread(task, \"dms-uml-source-import\")"));
        assertFalse(handler.contains("private static final class DialogProgress"));
    }

    @Test
    void cancellationShouldPropagateThroughTaskReporterAndLayoutLoops() throws Exception {
        String dialog = read("presentation/dialogs/OperationProgressDialog.java");
        String reporter = read("application/sourcecode/SourceCodeImportPhaseReporter.java");
        String layout = read("application/visual/VisualLayoutService.java");

        assertTrue(dialog.contains("task.cancel(true)"));
        assertTrue(reporter.contains("Thread.currentThread().isInterrupted()"));
        assertTrue(reporter.contains("CancellationException"));
        assertTrue(layout.contains("checkInterrupted()"));
    }

    private static String read(String relativePath) throws Exception {
        return Files.readString(MAIN.resolve(relativePath), StandardCharsets.UTF_8);
    }
}
