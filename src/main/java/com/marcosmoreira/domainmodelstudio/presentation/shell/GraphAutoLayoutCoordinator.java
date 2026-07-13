package com.marcosmoreira.domainmodelstudio.presentation.shell;

import com.marcosmoreira.domainmodelstudio.application.visual.VisualLayoutProgress;
import com.marcosmoreira.domainmodelstudio.domain.diagram.DiagramProject;
import java.util.Objects;
import java.util.concurrent.Callable;
import java.util.concurrent.atomic.AtomicBoolean;
import java.util.function.Predicate;
import javafx.concurrent.Task;

/** Ejecuta una sola autoorganización pesada de grafo y publica progreso en el shell. */
final class GraphAutoLayoutCoordinator {
    private final MainShellState shellState;
    private final AtomicBoolean running = new AtomicBoolean(false);

    GraphAutoLayoutCoordinator(MainShellState shellState) {
        this.shellState = Objects.requireNonNull(shellState, "shellState");
    }

    void runAdaptive(int elementCount, int directThreshold, Runnable directAction,
                     String operationMessage, Callable<DiagramProject> calculation,
                     Predicate<DiagramProject> applyResult, String completionMessage) {
        if (elementCount <= directThreshold) {
            directAction.run();
            return;
        }
        run(operationMessage, calculation, applyResult, completionMessage);
    }

    void run(String operationMessage, Callable<DiagramProject> calculation,
             Predicate<DiagramProject> applyResult, String completionMessage) {
        if (!running.compareAndSet(false, true)) {
            shellState.updateStatus("Ya hay una autoorganización de grafo en curso.");
            return;
        }
        shellState.beginOperation(operationMessage);
        Task<DiagramProject> task = task(calculation);
        task.messageProperty().addListener((observable, previous, current) ->
                shellState.updateOperation(current, task.getProgress()));
        task.progressProperty().addListener((observable, previous, current) ->
                shellState.updateOperation(task.getMessage(), current.doubleValue()));
        task.setOnSucceeded(event -> finish(applyResult, completionMessage, task));
        task.setOnCancelled(event -> stopWithFailure("Autoorganización cancelada."));
        task.setOnFailed(event -> stopWithFailure("No se pudo autoorganizar el grafo: "
                + (task.getException() == null ? "Error no especificado." : task.getException().getMessage())));
        Thread worker = new Thread(task, "dms-graph-auto-layout");
        worker.setDaemon(true);
        worker.start();
    }

    private Task<DiagramProject> task(Callable<DiagramProject> calculation) {
        return new Task<>() {
            @Override protected DiagramProject call() throws Exception {
                return VisualLayoutProgress.track(update -> {
                    updateMessage(update.message());
                    updateProgress(update.progress(), 1.0);
                }, calculation);
            }
        };
    }

    private void finish(Predicate<DiagramProject> applyResult, String message, Task<DiagramProject> task) {
        running.set(false);
        if (applyResult.test(task.getValue())) shellState.completeOperation(message);
        else shellState.failOperation("El proyecto cambió durante el cálculo; se descartó el layout anterior.");
    }

    private void stopWithFailure(String message) {
        running.set(false);
        shellState.failOperation(message);
    }
}
