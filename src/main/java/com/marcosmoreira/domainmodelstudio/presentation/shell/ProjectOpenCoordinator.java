package com.marcosmoreira.domainmodelstudio.presentation.shell;

import com.marcosmoreira.domainmodelstudio.application.ApplicationServices;
import com.marcosmoreira.domainmodelstudio.application.workspace.CreateWorkspaceRequest;
import com.marcosmoreira.domainmodelstudio.application.workspace.CreateWorkspaceResult;
import com.marcosmoreira.domainmodelstudio.application.workspace.WorkspaceSupportDecision;
import com.marcosmoreira.domainmodelstudio.domain.catalog.DiagramTypeDescriptor;
import com.marcosmoreira.domainmodelstudio.domain.catalog.DiagramTypeId;
import com.marcosmoreira.domainmodelstudio.domain.diagram.DiagramProject;
import com.marcosmoreira.domainmodelstudio.application.visual.VisualLayoutService;
import com.marcosmoreira.domainmodelstudio.application.visual.VisualLayoutProgress;
import com.marcosmoreira.domainmodelstudio.presentation.recent.RecentProjectEntry;
import com.marcosmoreira.domainmodelstudio.presentation.recent.RecentProjectStore;
import java.io.IOException;
import java.nio.file.Files;
import java.nio.file.Path;
import java.util.Objects;
import java.util.List;
import java.util.Optional;
import java.util.function.Consumer;
import javafx.stage.FileChooser;
import javafx.concurrent.Task;

/**
 * Coordina la apertura de proyectos .dms desde el shell.
 *
 * <p>La clase encapsula FileChooser, validación del workspace disponible y mensajes de
 * apertura. La activación de pestañas queda en el shell mediante el mismo puerto usado
 * por la creación de proyectos.</p>
 */
final class ProjectOpenCoordinator {

    private final MainShellState shellState;
    private final ApplicationServices applicationServices;
    private final ProjectCreationCoordinator.ProjectOpenTarget target;
    private final RecentProjectStore recentProjectStore = new RecentProjectStore();
    private final Consumer<List<RecentProjectEntry>> recentProjectsChanged;

    ProjectOpenCoordinator(
            MainShellState shellState,
            ApplicationServices applicationServices,
            ProjectCreationCoordinator.ProjectOpenTarget target,
            Consumer<List<RecentProjectEntry>> recentProjectsChanged
    ) {
        this.shellState = Objects.requireNonNull(shellState, "shellState");
        this.applicationServices = Objects.requireNonNull(applicationServices, "applicationServices");
        this.target = Objects.requireNonNull(target, "target");
        this.recentProjectsChanged = recentProjectsChanged == null ? ignored -> { } : recentProjectsChanged;
    }

    List<RecentProjectEntry> recentProjects() {
        return recentProjectStore.load();
    }

    void requestOpenProject() {
        FileChooser chooser = new FileChooser();
        chooser.setTitle("Abrir proyecto Domain Model Studio");
        chooser.getExtensionFilters().add(new FileChooser.ExtensionFilter(
                "Proyecto Domain Model Studio (*.dms)", "*.dms"));
        java.io.File file = chooser.showOpenDialog(null);
        if (file == null) {
            shellState.updateStatus("Apertura cancelada.");
            return;
        }
        openProject(file.toPath(), false);
    }

    void requestOpenRecentProject(Path projectFile) {
        if (projectFile == null) {
            return;
        }
        Path normalized = projectFile.toAbsolutePath().normalize();
        if (!Files.isRegularFile(normalized)) {
            recentProjectsChanged.accept(recentProjectStore.remove(normalized));
            shellState.updateStatus("El proyecto reciente ya no existe y fue retirado de la lista: " + normalized);
            return;
        }
        openProject(normalized, true);
    }

    private void openProject(Path projectFile, boolean fromRecent) {
        shellState.beginOperation("Abriendo proyecto…");
        Task<DiagramProject> task = new Task<>() {
            @Override
            protected DiagramProject call() throws Exception {
                updateMessage("Leyendo proyecto…");
                DiagramProject opened = applicationServices.openProjectUseCase().open(projectFile);
                updateMessage("Verificando layout visual…");
                return VisualLayoutProgress.track(update -> {
                    updateMessage(update.message());
                    updateProgress(update.progress(), 1.0);
                }, () -> new VisualLayoutService().ensureVisualLayout(opened));
            }
        };
        task.messageProperty().addListener((observable, previous, current) ->
                shellState.updateOperation(current, task.getProgress()));
        task.progressProperty().addListener((observable, previous, current) ->
                shellState.updateOperation(task.getMessage(), current.doubleValue()));
        task.setOnSucceeded(event -> {
            try {
                openLoadedProject(task.getValue(), projectFile);
                recentProjectsChanged.accept(recentProjectStore.record(projectFile));
                shellState.completeOperation("Proyecto abierto en una pestaña nueva desde: "
                        + projectFile.toAbsolutePath());
            } catch (IllegalArgumentException exception) {
                shellState.failOperation("No se pudo abrir el proyecto: " + exception.getMessage());
            }
        });
        task.setOnFailed(event -> {
            Throwable exception = task.getException();
            if (fromRecent && !Files.isRegularFile(projectFile)) {
                recentProjectsChanged.accept(recentProjectStore.remove(projectFile));
            }
            shellState.failOperation("No se pudo abrir el proyecto: "
                    + (exception == null ? "Error no especificado." : exception.getMessage()));
        });
        Thread worker = new Thread(task, "dms-project-open");
        worker.setDaemon(true);
        worker.start();
    }

    private void openLoadedProject(DiagramProject project, Path projectFile) {
        DiagramTypeDescriptor descriptor = findDiagramTypeDescriptor(project.metadata().diagramTypeId())
                .orElseThrow(() -> new IllegalArgumentException(
                        "Tipo de proyecto no registrado en el catálogo: "
                                + project.metadata().diagramTypeId().value()));
        CreateWorkspaceResult workspaceResult = applicationServices.createWorkspaceUseCase().execute(
                new CreateWorkspaceRequest(descriptor.id(), project.metadata().title()));
        if (workspaceResult.decision() == WorkspaceSupportDecision.PRODUCT_VIEW) {
            target.openProject(project, "Proyecto abierto", false, projectFile);
            return;
        }
        if (workspaceResult.decision() == WorkspaceSupportDecision.PLANNING_VIEW) {
            target.openPlaceholder(project, descriptor, false, "Proyecto abierto", projectFile);
            return;
        }
        throw new IllegalArgumentException(workspaceResult.userMessage());
    }

    private Optional<DiagramTypeDescriptor> findDiagramTypeDescriptor(DiagramTypeId diagramTypeId) {
        return applicationServices.listDiagramTypesUseCase().execute().stream()
                .filter(type -> type.id().equals(diagramTypeId))
                .findFirst();
    }
}
