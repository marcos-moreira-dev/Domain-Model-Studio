package com.marcosmoreira.domainmodelstudio.presentation.shell;

import com.marcosmoreira.domainmodelstudio.application.ApplicationServices;
import com.marcosmoreira.domainmodelstudio.application.batchexport.ClientBatchExportItemResult;
import com.marcosmoreira.domainmodelstudio.application.batchexport.ClientBatchExportRequest;
import com.marcosmoreira.domainmodelstudio.application.batchexport.ClientBatchExportMode;
import com.marcosmoreira.domainmodelstudio.application.batchexport.ClientBatchExportResult;
import com.marcosmoreira.domainmodelstudio.application.batchexport.OpenProjectExportItem;
import com.marcosmoreira.domainmodelstudio.domain.diagram.DiagramProject;
import com.marcosmoreira.domainmodelstudio.presentation.exportable.ActiveOutputResolver;
import com.marcosmoreira.domainmodelstudio.presentation.exportable.ExportFormat;
import com.marcosmoreira.domainmodelstudio.presentation.exportable.ExportableOutput;
import com.marcosmoreira.domainmodelstudio.presentation.exportable.ProjectExportFormatPolicy;
import java.awt.Desktop;
import java.io.IOException;
import java.nio.file.Files;
import java.nio.file.Path;
import java.nio.file.StandardOpenOption;
import java.util.ArrayList;
import java.util.List;
import java.util.Map;
import java.util.Objects;
import java.util.Optional;
import java.util.Set;
import java.util.function.BiConsumer;
import java.util.function.Function;
import java.util.function.Consumer;
import java.util.function.Supplier;
import javafx.animation.PauseTransition;
import javafx.concurrent.Task;
import javafx.stage.Window;
import javafx.util.Duration;

/**
 * Orquesta la exportación de todas las pestañas abiertas para entrega a cliente.
 *
 * <p>Este flujo es deliberadamente impuro: abre un selector de carpeta, activa pestañas
 * para tomar snapshots PNG de la vista visual y escribe un resumen en el manifiesto. Al
 * aislarlo aquí, el {@link MainShellCommandHandler} conserva solo la decisión de menú y
 * no carga con la construcción del lote, los snapshots ni la restauración de pestaña.</p>
 */
final class ClientBatchExportCoordinator {

    private final MainShellState shellState;
    private final ApplicationServices applicationServices;
    private final ProjectExportFormatPolicy projectExportFormatPolicy;
    private final ActiveOutputResolver activeOutputResolver;
    private final Map<String, ProjectSession> projectSessions;
    private final Function<ProjectSession, DiagramProject> projectForSaving;
    private final BiConsumer<ProjectSession, String> projectActivator;
    private final Runnable homeActivator;
    private final Supplier<String> activeTabIdSupplier;

    ClientBatchExportCoordinator(
            MainShellState shellState,
            ApplicationServices applicationServices,
            ProjectExportFormatPolicy projectExportFormatPolicy,
            ActiveOutputResolver activeOutputResolver,
            Map<String, ProjectSession> projectSessions,
            Function<ProjectSession, DiagramProject> projectForSaving,
            BiConsumer<ProjectSession, String> projectActivator,
            Runnable homeActivator,
            Supplier<String> activeTabIdSupplier
    ) {
        this.shellState = Objects.requireNonNull(shellState, "shellState");
        this.applicationServices = Objects.requireNonNull(applicationServices, "applicationServices");
        this.projectExportFormatPolicy = Objects.requireNonNull(projectExportFormatPolicy, "projectExportFormatPolicy");
        this.activeOutputResolver = Objects.requireNonNull(activeOutputResolver, "activeOutputResolver");
        this.projectSessions = Objects.requireNonNull(projectSessions, "projectSessions");
        this.projectForSaving = Objects.requireNonNull(projectForSaving, "projectForSaving");
        this.projectActivator = Objects.requireNonNull(projectActivator, "projectActivator");
        this.homeActivator = Objects.requireNonNull(homeActivator, "homeActivator");
        this.activeTabIdSupplier = Objects.requireNonNull(activeTabIdSupplier, "activeTabIdSupplier");
    }

    void requestExportClientBatch() {
        if (projectSessions.isEmpty()) {
            shellState.updateStatus("No hay proyectos abiertos para exportar.");
            return;
        }
        Optional<ClientBatchExportOptions> selectedOptions = ClientBatchExportOptionsDialog.show(activeWindow());
        if (selectedOptions.isEmpty()) {
            shellState.updateStatus("Exportación cancelada.");
            return;
        }

        ClientBatchExportOptions options = selectedOptions.get();
        String originalActiveTabId = activeTabIdSupplier.get();
        ClientBatchExportProgressDialog progressDialog = ClientBatchExportProgressDialog.forExport(
                options.destinationRoot(), options.mode(), projectSessions.size());
        progressDialog.update("Preparando pestañas abiertas para exportación...");
        progressDialog.show();
        PauseTransition delay = new PauseTransition(Duration.millis(40));
        delay.setOnFinished(event -> prepareAndStartExport(options, originalActiveTabId, progressDialog));
        delay.play();
    }

    private void prepareAndStartExport(
            ClientBatchExportOptions options,
            String originalActiveTabId,
            ClientBatchExportProgressDialog progressDialog
    ) {
        Path destinationRoot = options.destinationRoot();
        ClientBatchExportMode mode = options.mode();
        try {
            List<OpenProjectExportItem> items = openProjectExportItems();
            if (items.isEmpty()) {
                restoreActiveTab(originalActiveTabId);
                progressDialog.close();
                shellState.updateStatus("No hay proyectos exportables en las pestañas abiertas.");
                return;
            }
            ClientBatchExportRequest request = new ClientBatchExportRequest(
                    clientNameFromDestination(destinationRoot),
                    destinationRoot,
                    items,
                    mode,
                    options.includeSvg(),
                    options.includeMarkdown(),
                    options.generateReadmeIndex());
            startExportTask(request, options, originalActiveTabId, progressDialog);
        } catch (IllegalArgumentException | IllegalStateException exception) {
            restoreActiveTab(originalActiveTabId);
            progressDialog.close();
            shellState.updateStatus("No se pudieron preparar los proyectos abiertos: " + exception.getMessage());
        }
    }

    private void startExportTask(
            ClientBatchExportRequest request,
            ClientBatchExportOptions options,
            String originalActiveTabId,
            ClientBatchExportProgressDialog progressDialog
    ) {
        Task<ClientBatchExportResult> task = new Task<>() {
            @Override
            protected ClientBatchExportResult call() throws Exception {
                updateMessage("Generando archivos de exportación en segundo plano...");
                return applicationServices.exportOpenProjectsForClientUseCase().export(request);
            }
        };
        progressDialog.bind(task);
        task.setOnSucceeded(event -> {
            ClientBatchExportResult result = task.getValue();
            progressDialog.setCancelAction(() -> { });
            exportPendingPngSnapshotsGradually(
                    result,
                    0,
                    0,
                    progressDialog,
                    pngCount -> finishExport(result, pngCount, options, originalActiveTabId, progressDialog),
                    exception -> failExport(exception, originalActiveTabId, progressDialog),
                    () -> cancelExport(originalActiveTabId, progressDialog));
        });
        task.setOnCancelled(event -> {
            restoreActiveTab(originalActiveTabId);
            progressDialog.close();
            shellState.updateStatus("Exportación de proyectos abiertos cancelada.");
        });
        task.setOnFailed(event -> failExport(task.getException(), originalActiveTabId, progressDialog));
        progressDialog.show();
        Thread worker = new Thread(task, "dms-client-batch-export");
        worker.setDaemon(true);
        worker.start();
    }

    private Window activeWindow() {
        return Window.getWindows().stream()
                .filter(Window::isShowing)
                .findFirst()
                .orElse(null);
    }

    private List<OpenProjectExportItem> openProjectExportItems() {
        List<OpenProjectExportItem> items = new ArrayList<>();
        for (EditorTabViewState tab : shellState.editorTabs()) {
            ProjectSession session = projectSessions.get(tab.id());
            if (session == null || session.isPlaceholder()) {
                continue;
            }
            projectActivator.accept(session, "Preparando exportación por lote");
            DiagramProject project = projectForSaving.apply(session);
            if (project == null) {
                continue;
            }
            Optional<ExportableOutput> activeOutput = activeOutputResolver.activeOutput();
            Set<ExportFormat> formats = activeOutput
                    .map(output -> output.descriptor().supportedFormats())
                    .orElseGet(() -> projectExportFormatPolicy.formatsForProject(project, true));
            if (formats.isEmpty()) {
                continue;
            }
            DiagramProject outputProject = activeOutput
                    .flatMap(ExportableOutput::visualProject)
                    .orElse(project);
            String fileStem = activeOutput
                    .map(output -> output.descriptor().suggestedFileStem())
                    .orElse(project.metadata().id());
            items.add(new OpenProjectExportItem(
                    session.tabId,
                    session.title(),
                    project.metadata().diagramTypeId(),
                    project,
                    sourceMarkdownPath(project),
                    formats.contains(ExportFormat.MARKDOWN),
                    formats.contains(ExportFormat.SVG),
                    formats.contains(ExportFormat.PNG),
                    formats.contains(ExportFormat.PDF),
                    outputProject,
                    fileStem));
        }
        return items;
    }

    private Optional<Path> sourceMarkdownPath(DiagramProject project) {
        String rawPath = project.metadata().sourceMarkdownPath();
        if (rawPath == null || rawPath.isBlank()) {
            return Optional.empty();
        }
        return Optional.of(Path.of(rawPath));
    }

    private String clientNameFromDestination(Path destinationRoot) {
        Path fileName = destinationRoot.getFileName();
        return fileName == null ? "proyectos_abiertos" : fileName.toString();
    }

    private void exportPendingPngSnapshotsGradually(
            ClientBatchExportResult result,
            int index,
            int exported,
            ClientBatchExportProgressDialog progressDialog,
            Consumer<Integer> onFinished,
            Consumer<Exception> onFailed,
            Runnable onCancelled
    ) {
        if (progressDialog.cancellationRequested()) {
            onCancelled.run();
            return;
        }
        if (index >= result.itemResults().size()) {
            onFinished.accept(exported);
            return;
        }
        ClientBatchExportItemResult itemResult = result.itemResults().get(index);
        Optional<Path> pngTarget = itemResult.pendingPngTarget();
        int nextExported = exported;
        try {
            if (pngTarget.isPresent()) {
                progressDialog.update("Exportando PNG " + (index + 1) + " de "
                        + result.itemResults().size() + ": " + itemResult.displayName());
                ProjectSession session = projectSessions.get(itemResult.tabId());
                if (session != null && !session.isPlaceholder()) {
                    projectActivator.accept(session, "Exportando PNG");
                    var activeOutput = activeOutputResolver.activeOutput();
                    if (activeOutput.isEmpty() || activeOutput.get().pngAction().isEmpty()) {
                        throw new IllegalStateException("La pestaña '" + itemResult.displayName()
                                + "' no ofrece PNG exportable.");
                    }
                    activeOutput.get().pngAction().orElseThrow().export(pngTarget.get());
                    nextExported++;
                }
            }
        } catch (IOException | IllegalArgumentException | IllegalStateException exception) {
            onFailed.accept(exception);
            return;
        }
        int nextIndex = index + 1;
        int finalNextExported = nextExported;
        PauseTransition pause = new PauseTransition(Duration.millis(30));
        pause.setOnFinished(event -> exportPendingPngSnapshotsGradually(
                result,
                nextIndex,
                finalNextExported,
                progressDialog,
                onFinished,
                onFailed,
                onCancelled));
        pause.play();
    }

    private void finishExport(
            ClientBatchExportResult result,
            int pngCount,
            ClientBatchExportOptions options,
            String originalActiveTabId,
            ClientBatchExportProgressDialog progressDialog
    ) {
        try {
            appendPngSnapshotSummary(result, pngCount);
            restoreActiveTab(originalActiveTabId);
            progressDialog.close();
            shellState.updateStatus("Exportación de proyectos abiertos lista (" + options.mode().displayName() + "): "
                    + result.itemResults().size() + " proyectos, "
                    + (result.exportedFiles().size() + pngCount) + " archivos en "
                    + result.rootFolder().toAbsolutePath());
            if (options.openFolderWhenFinished()) {
                openFolder(result.rootFolder());
            }
        } catch (IOException | IllegalArgumentException | IllegalStateException exception) {
            failExport(exception, originalActiveTabId, progressDialog);
        }
    }

    private void failExport(Throwable exception, String originalActiveTabId, ClientBatchExportProgressDialog progressDialog) {
        restoreActiveTab(originalActiveTabId);
        progressDialog.close();
        String message = exception == null ? "Error no especificado." : exception.getMessage();
        shellState.updateStatus("No se pudieron exportar los proyectos abiertos: " + message);
    }

    private void cancelExport(String originalActiveTabId, ClientBatchExportProgressDialog progressDialog) {
        restoreActiveTab(originalActiveTabId);
        progressDialog.close();
        shellState.updateStatus("Exportación de proyectos abiertos cancelada.");
    }

    private void openFolder(Path folder) {
        try {
            if (Desktop.isDesktopSupported()) {
                Desktop.getDesktop().open(folder.toFile());
            }
        } catch (IOException | IllegalArgumentException ignored) {
            shellState.updateStatus("Exportación lista, pero no se pudo abrir automáticamente la carpeta: "
                    + folder.toAbsolutePath());
        }
    }

    private void appendPngSnapshotSummary(ClientBatchExportResult result, int pngCount) throws IOException {
        if (result.manifestFile() == null || !Files.exists(result.manifestFile())) {
            return;
        }
        StringBuilder builder = new StringBuilder();
        builder.append("\n## PNG exportados desde la vista visual\n\n");
        if (pngCount == 0) {
            builder.append("No se exportaron PNG desde vistas visuales.\n");
        } else {
            for (ClientBatchExportItemResult itemResult : result.itemResults()) {
                itemResult.pendingPngTarget().ifPresent(path -> {
                    if (Files.exists(path)) {
                        builder.append("- `")
                                .append(result.rootFolder().relativize(path))
                                .append("`\n");
                    }
                });
            }
        }
        Files.writeString(result.manifestFile(), builder.toString(), StandardOpenOption.APPEND);
    }

    private void restoreActiveTab(String originalActiveTabId) {
        if (originalActiveTabId != null && projectSessions.containsKey(originalActiveTabId)) {
            projectActivator.accept(projectSessions.get(originalActiveTabId), "Proyecto abierto");
        } else if (!projectSessions.isEmpty()) {
            projectActivator.accept(projectSessions.values().iterator().next(), "Proyecto abierto");
        } else {
            homeActivator.run();
        }
    }
}
