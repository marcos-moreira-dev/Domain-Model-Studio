package com.marcosmoreira.domainmodelstudio.presentation.shell.commands;

import com.marcosmoreira.domainmodelstudio.application.importbatch.MarkdownBatchImportItemResult;
import com.marcosmoreira.domainmodelstudio.application.importbatch.MarkdownBatchImportResult;
import com.marcosmoreira.domainmodelstudio.application.importmodel.ImportMarkdownModelResult;
import com.marcosmoreira.domainmodelstudio.application.importmodel.ImportedProjectVisualPreparationUseCase;
import com.marcosmoreira.domainmodelstudio.domain.diagram.DiagramProject;
import com.marcosmoreira.domainmodelstudio.application.visual.VisualLayoutService;
import com.marcosmoreira.domainmodelstudio.application.visual.VisualLayoutProgress;
import com.marcosmoreira.domainmodelstudio.presentation.shell.MainShellState;
import java.nio.file.Path;
import java.util.ArrayList;
import java.util.List;
import java.util.Objects;
import java.util.function.Consumer;
import javafx.animation.PauseTransition;
import javafx.application.Platform;
import javafx.concurrent.Task;
import javafx.util.Duration;

/** Abre en tandas los proyectos importados para evitar pausas largas del hilo JavaFX. */
final class MarkdownImportedProjectBatchOpener {

    private static final int BATCH_SIZE = 2;

    private final ProjectTabOpener projectTabOpener;
    private final ImportedProjectVisualPreparationUseCase visualPreparationUseCase;
    private final MainShellState shellState;
    private final VisualLayoutService visualLayoutService = new VisualLayoutService();

    MarkdownImportedProjectBatchOpener(
            ProjectTabOpener projectTabOpener,
            ImportedProjectVisualPreparationUseCase visualPreparationUseCase,
            MainShellState shellState
    ) {
        this.projectTabOpener = Objects.requireNonNull(projectTabOpener, "projectTabOpener");
        this.visualPreparationUseCase = Objects.requireNonNull(visualPreparationUseCase, "visualPreparationUseCase");
        this.shellState = Objects.requireNonNull(shellState, "shellState");
    }

    void open(MarkdownBatchImportResult result, Consumer<Integer> onFinished) {
        Runnable action = () -> prepareInBackground(result.importedItems(), onFinished);
        if (Platform.isFxApplicationThread()) {
            action.run();
        } else {
            Platform.runLater(action);
        }
    }

    private void prepareInBackground(
            List<MarkdownBatchImportItemResult> items,
            Consumer<Integer> onFinished
    ) {
        shellState.beginOperation("Preparando diagramas importados…");
        Task<List<PreparedImportedProject>> task = new Task<>() {
            @Override
            protected List<PreparedImportedProject> call() throws Exception {
                List<PreparedImportedProject> prepared = new ArrayList<>();
                int total = Math.max(1, items.size());
                for (int index = 0; index < items.size(); index++) {
                    if (isCancelled()) {
                        break;
                    }
                    MarkdownBatchImportItemResult item = items.get(index);
                    ImportMarkdownModelResult importResult = item.importResult().orElse(null);
                    if (importResult != null) {
                        updateMessage("Calculando layout " + (index + 1) + " de " + items.size() + "…");
                        int currentIndex = index;
                        DiagramProject project = VisualLayoutProgress.track(update -> {
                            updateMessage(update.message());
                            updateProgress(currentIndex + Math.max(0.0, update.progress()), total);
                        }, () -> visualLayoutService.ensureVisualLayout(
                                visualPreparationUseCase.prepare(importResult.project())));
                        prepared.add(new PreparedImportedProject(project, item.displayName(), item.sourceFile()));
                    }
                    updateProgress(index + 1, total);
                }
                return List.copyOf(prepared);
            }
        };
        task.messageProperty().addListener((observable, previous, current) ->
                shellState.updateOperation(current, task.getProgress()));
        task.progressProperty().addListener((observable, previous, current) ->
                shellState.updateOperation(task.getMessage(), current.doubleValue()));
        task.setOnSucceeded(event -> openOnFxThread(task.getValue(), 0, 0, onFinished));
        task.setOnCancelled(event -> shellState.failOperation("Preparación de diagramas cancelada."));
        task.setOnFailed(event -> {
            Throwable exception = task.getException();
            shellState.failOperation("No se pudieron preparar los diagramas: "
                    + (exception == null ? "Error no especificado." : exception.getMessage()));
        });
        Thread worker = new Thread(task, "dms-imported-layout-preparation");
        worker.setDaemon(true);
        worker.start();
    }

    private void openOnFxThread(
            List<PreparedImportedProject> items,
            int index,
            int opened,
            Consumer<Integer> onFinished
    ) {
        int current = index;
        int openedNow = opened;
        int end = Math.min(items.size(), index + BATCH_SIZE);
        while (current < end) {
            if (openOne(items.get(current))) {
                openedNow++;
            }
            current++;
        }
        shellState.updateOperation("Abriendo pestañas: " + openedNow + " de " + items.size() + "…",
                items.isEmpty() ? 1.0 : (double) openedNow / items.size());
        if (current >= items.size()) {
            int finalOpened = openedNow;
            shellState.completeOperation("Diagramas importados listos.");
            Platform.runLater(() -> onFinished.accept(finalOpened));
            return;
        }
        int nextIndex = current;
        int nextOpened = openedNow;
        PauseTransition pause = new PauseTransition(Duration.millis(20));
        pause.setOnFinished(event -> openOnFxThread(items, nextIndex, nextOpened, onFinished));
        pause.play();
    }

    private boolean openOne(PreparedImportedProject item) {
        projectTabOpener.openMarkdownProjectInNewTab(item.project(), item.displayName(), true, item.sourceFile());
        return true;
    }

    private record PreparedImportedProject(DiagramProject project, String displayName, Path sourceFile) { }
}
