package com.marcosmoreira.domainmodelstudio.presentation.shell;

import com.marcosmoreira.domainmodelstudio.application.visual.VisualLayoutService;
import com.marcosmoreira.domainmodelstudio.application.visual.VisualLayoutProgress;
import com.marcosmoreira.domainmodelstudio.domain.diagram.DiagramProject;
import com.marcosmoreira.domainmodelstudio.presentation.modulemap.ModuleMapViewModel;
import java.util.Objects;
import javafx.concurrent.Task;

/** Comandos del mapa administrativo de módulos. */
final class ModuleMapShellCommands {

    private final MainShellState shellState;
    private final ModuleMapViewModel viewModel;
    private final ProjectValidationCoordinator validationCoordinator;
    private boolean layoutRunning;

    ModuleMapShellCommands(
            MainShellState shellState,
            ModuleMapViewModel viewModel,
            ProjectValidationCoordinator validationCoordinator
    ) {
        this.shellState = Objects.requireNonNull(shellState, "shellState");
        this.viewModel = Objects.requireNonNull(viewModel, "viewModel");
        this.validationCoordinator = Objects.requireNonNull(validationCoordinator, "validationCoordinator");
    }

    void requestAddModule() {
        if (!ensureActive("agregar módulo")) {
            return;
        }
        viewModel.addModule();
    }

    void requestAddSubmodule() {
        if (!ensureActive("agregar submódulo")) {
            return;
        }
        viewModel.addSubmodule();
    }

    void requestAddDependency() {
        if (!ensureActive("agregar dependencia")) {
            return;
        }
        viewModel.addDependency();
    }

    void requestRemoveItem() {
        if (!ensureActive("eliminar elementos")) {
            return;
        }
        viewModel.removeSelected();
    }

    void requestValidate() {
        validationCoordinator.validateModuleMap();
    }

    void requestRegenerateLayout() {
        if (!ensureActive("autoorganizar")) {
            return;
        }
        if (layoutRunning) {
            shellState.updateStatus("El mapa de módulos ya se está autoorganizando.");
            return;
        }
        DiagramProject snapshot = viewModel.currentProject();
        layoutRunning = true;
        shellState.beginOperation("Autoorganizando mapa de módulos…");
        Task<DiagramProject> task = new Task<>() {
            @Override
            protected DiagramProject call() throws Exception {
                return VisualLayoutProgress.track(update -> {
                    updateMessage(update.message());
                    updateProgress(update.progress(), 1.0);
                }, () -> new VisualLayoutService().regenerateVisualLayout(snapshot));
            }
        };
        task.messageProperty().addListener((observable, previous, current) ->
                shellState.updateOperation(current, task.getProgress()));
        task.progressProperty().addListener((observable, previous, current) ->
                shellState.updateOperation(task.getMessage(), current.doubleValue()));
        task.setOnSucceeded(event -> {
            layoutRunning = false;
            if (viewModel.applyReorganizedProject(snapshot, task.getValue())) {
                shellState.completeOperation("Mapa de módulos autoorganizado.");
            } else {
                shellState.failOperation("El mapa cambió durante el cálculo; se descartó el layout anterior.");
            }
        });
        task.setOnCancelled(event -> {
            layoutRunning = false;
            shellState.failOperation("Autoorganización del mapa cancelada.");
        });
        task.setOnFailed(event -> {
            layoutRunning = false;
            Throwable exception = task.getException();
            shellState.failOperation("No se pudo autoorganizar el mapa: "
                    + (exception == null ? "Error no especificado." : exception.getMessage()));
        });
        Thread worker = new Thread(task, "dms-module-map-auto-layout");
        worker.setDaemon(true);
        worker.start();
    }

    private boolean ensureActive(String action) {
        if (viewModel.active()) {
            return true;
        }
        shellState.updateStatus("Abre un mapa de módulos para " + action + ".");
        return false;
    }
}
