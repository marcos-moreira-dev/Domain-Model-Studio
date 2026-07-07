package com.marcosmoreira.domainmodelstudio.presentation.shell.commands;

import com.marcosmoreira.domainmodelstudio.application.sourcecode.SourceCodeImportPreview;
import com.marcosmoreira.domainmodelstudio.application.sourcecode.SourceCodeImportProgress;
import com.marcosmoreira.domainmodelstudio.application.sourcecode.SourceCodeImportRequest;
import com.marcosmoreira.domainmodelstudio.application.sourcecode.SourceCodeImportStage;
import com.marcosmoreira.domainmodelstudio.application.sourcecode.SourceRepositoryPracticalScopePolicy;
import com.marcosmoreira.domainmodelstudio.application.umlclass.PreparedSourceCodeUmlWorkspace;
import com.marcosmoreira.domainmodelstudio.application.umlclass.SourceCodeUmlGenerationOutcome;
import com.marcosmoreira.domainmodelstudio.application.umlclass.SourceCodeUmlWorkspacePreparer;
import com.marcosmoreira.domainmodelstudio.presentation.dialogs.OperationProgressDialog;
import com.marcosmoreira.domainmodelstudio.presentation.dialogs.SourceCodeImportPreviewDialog;
import java.nio.file.Path;
import java.util.Objects;
import java.util.Optional;
import java.util.concurrent.CancellationException;
import java.util.concurrent.ExecutionException;
import java.util.concurrent.ExecutorService;
import java.util.concurrent.Executors;
import java.util.concurrent.Future;
import java.util.concurrent.TimeUnit;
import java.util.concurrent.TimeoutException;
import java.util.concurrent.ThreadFactory;
import java.util.concurrent.atomic.AtomicReference;
import java.util.function.Consumer;
import java.util.function.Function;
import javafx.concurrent.Task;
import javafx.stage.Window;

/** Orquesta preview, parsing, layout inicial y publicación sin ejecutar trabajo pesado en JavaFX. */
final class SourceCodeImportAsyncCoordinator {
    private static final long PREVIEW_HEARTBEAT_MILLIS = 500L;
    private static final long PREVIEW_TIMEOUT_SECONDS = 45L;
    private final ShellCommandContext context;
    private final ProjectTabOpener projectTabOpener;
    private final Function<SourceCodeImportRequest, SourceCodeImportPreview> previewer;
    private final Runnable noImportableHandler;
    private final Consumer<Throwable> failureHandler;
    private final SourceCodeUmlWorkspacePreparer workspacePreparer = new SourceCodeUmlWorkspacePreparer();
    private final ExecutorService executor = Executors.newSingleThreadExecutor(new ImportThreadFactory());
    private final ExecutorService previewExecutor = Executors.newCachedThreadPool(new PreviewThreadFactory());
    private final AtomicReference<Task<?>> activeTask = new AtomicReference<>();

    SourceCodeImportAsyncCoordinator(
            ShellCommandContext context,
            ProjectTabOpener projectTabOpener,
            Function<SourceCodeImportRequest, SourceCodeImportPreview> previewer,
            Runnable noImportableHandler,
            Consumer<Throwable> failureHandler
    ) {
        this.context = Objects.requireNonNull(context, "context");
        this.projectTabOpener = Objects.requireNonNull(projectTabOpener, "projectTabOpener");
        this.previewer = Objects.requireNonNull(previewer, "previewer");
        this.noImportableHandler = noImportableHandler == null ? () -> { } : noImportableHandler;
        this.failureHandler = failureHandler == null ? ignored -> { } : failureHandler;
    }

    boolean previewAndImport(Path sourceDirectory) {
        Objects.requireNonNull(sourceDirectory, "sourceDirectory");
        if (operationActive()) {
            context.shellState().updateStatus("Ya hay una importación desde código en progreso.");
            return false;
        }
        SourceCodeImportRequest request = SourceCodeImportRequest.flexible(sourceDirectory);
        Task<SourceCodeImportPreview> task = previewTask(request);
        OperationProgressDialog progress = progressDialog(
                "Preparando importación desde código",
                "Analizando el repositorio sin bloquear la interfaz",
                sourceDirectory);
        installPreviewLifecycle(task, progress, request);
        return submit(task, progress);
    }

    private Task<SourceCodeImportPreview> previewTask(SourceCodeImportRequest request) {
        return new Task<>() {
            @Override
            protected SourceCodeImportPreview call() {
                report(SourceCodeImportProgress.at(SourceCodeImportStage.DISCOVERING_SOURCES,
                        "Detectando raíces, archivos y tecnologías del repositorio."));
                SourceCodeImportPreview preview = runPreviewWithHeartbeat(request);
                report(SourceCodeImportProgress.at(SourceCodeImportStage.READING_MANIFEST,
                        "Revisando perfiles versionados, avisos y riesgos semánticos."));
                return preview;
            }

            private SourceCodeImportPreview runPreviewWithHeartbeat(SourceCodeImportRequest request) {
                Future<SourceCodeImportPreview> future = previewExecutor.submit(() -> previewer.apply(request));
                long started = System.nanoTime();
                try {
                    while (true) {
                        if (isCancelled() || Thread.currentThread().isInterrupted()) {
                            future.cancel(true);
                            throw new CancellationException("Preparación de importación cancelada.");
                        }
                        try {
                            return future.get(PREVIEW_HEARTBEAT_MILLIS, TimeUnit.MILLISECONDS);
                        } catch (TimeoutException waiting) {
                            long elapsedSeconds = TimeUnit.NANOSECONDS.toSeconds(System.nanoTime() - started);
                            if (elapsedSeconds >= PREVIEW_TIMEOUT_SECONDS) {
                                future.cancel(true);
                                throw new IllegalStateException(
                                        "La vista previa excedió " + PREVIEW_TIMEOUT_SECONDS
                                                + " s. Prueba con una raíz fuente más específica o revisa el runtime del lenguaje.");
                            }
                            updateMessage("Analizando repositorio · " + elapsedSeconds
                                    + " s transcurridos; puedes cancelar sin cerrar la aplicación.");
                            updateProgress(-1.0, 1.0);
                        }
                    }
                } catch (InterruptedException exception) {
                    future.cancel(true);
                    Thread.currentThread().interrupt();
                    throw new CancellationException("Preparación de importación interrumpida.");
                } catch (ExecutionException exception) {
                    Throwable cause = exception.getCause();
                    if (cause instanceof RuntimeException runtime) {
                        throw runtime;
                    }
                    if (cause instanceof Error error) {
                        throw error;
                    }
                    throw new IllegalStateException("Falló la vista previa del repositorio.", cause);
                } finally {
                    if (isCancelled()) {
                        future.cancel(true);
                    }
                }
            }

            private void report(SourceCodeImportProgress progress) {
                updateMessage(progress.displayLine());
                updateProgress(progress.progress(), 1.0);
            }
        };
    }

    private void installPreviewLifecycle(
            Task<SourceCodeImportPreview> task,
            OperationProgressDialog progress,
            SourceCodeImportRequest initialRequest
    ) {
        task.setOnSucceeded(event -> {
            finishTask(task, progress);
            SourceCodeImportPreview preview = task.getValue();
            if (preview == null || !preview.importable()) {
                noImportableHandler.run();
                return;
            }
            Optional<SourceCodeImportRequest> confirmed = SourceCodeImportPreviewDialog.showConfirmation(
                    activeOwner(),
                    preview,
                    initialRequest,
                    previewer);
            confirmed.ifPresent(this::startImport);
        });
        task.setOnCancelled(event -> {
            finishTask(task, progress);
            context.shellState().updateStatus("Preparación de importación cancelada.");
        });
        task.setOnFailed(event -> {
            finishTask(task, progress);
            failureHandler.accept(task.getException());
        });
    }

    private void startImport(SourceCodeImportRequest request) {
        if (operationActive()) {
            context.shellState().updateStatus("Ya hay una importación desde código en progreso.");
            return;
        }
        Task<PreparedSourceCodeUmlWorkspace> task = importTask(request);
        OperationProgressDialog progress = progressDialog(
                "Generando UML desde código fuente",
                "Importación, layout y preparación visual en segundo plano",
                request.projectRoot());
        installImportLifecycle(task, progress);
        submit(task, progress);
    }

    private Task<PreparedSourceCodeUmlWorkspace> importTask(SourceCodeImportRequest request) {
        return new Task<>() {
            @Override
            protected PreparedSourceCodeUmlWorkspace call() {
                SourceCodeUmlGenerationOutcome outcome = context.applicationServices().importServices()
                        .generateUmlClassDiagramFromSourceCodeUseCase()
                        .generateDetailed(request, ignored -> { }, this::report);
                if (isCancelled() || Thread.currentThread().isInterrupted()) {
                    throw new java.util.concurrent.CancellationException("Importación cancelada.");
                }
                PreparedSourceCodeUmlWorkspace prepared = workspacePreparer.prepare(request, outcome, this::report);
                if (isCancelled()) {
                    prepared.close();
                    return null;
                }
                report(SourceCodeImportProgress.at(SourceCodeImportStage.PUBLISHING_RENDER,
                        "Publicando la pestaña; el lienzo continuará por lotes cuando sea necesario."));
                return prepared;
            }

            private void report(SourceCodeImportProgress progress) {
                if (isCancelled()) {
                    return;
                }
                updateMessage(progress.displayLine());
                updateProgress(progress.progress(), 1.0);
            }
        };
    }

    private void installImportLifecycle(Task<PreparedSourceCodeUmlWorkspace> task, OperationProgressDialog progress) {
        task.setOnSucceeded(event -> {
            PreparedSourceCodeUmlWorkspace prepared = task.getValue();
            if (prepared == null) {
                finishTask(task, progress);
                return;
            }
            try {
                projectTabOpener.openSourceProjectInNewTab(
                        prepared.project(),
                        "UML Clases importado desde código",
                        true,
                        prepared.repositorySession());
                context.shellState().updateStatus("UML desde código importado y preparado.");
            } catch (RuntimeException | Error failure) {
                prepared.close();
                failureHandler.accept(failure);
            } finally {
                finishTask(task, progress);
            }
        });
        task.setOnCancelled(event -> {
            finishTask(task, progress);
            context.shellState().updateStatus("Importación desde código cancelada; se conserva el estado anterior.");
        });
        task.setOnFailed(event -> {
            finishTask(task, progress);
            failureHandler.accept(task.getException());
        });
    }

    private OperationProgressDialog progressDialog(String title, String header, Path sourceRoot) {
        return OperationProgressDialog.create(
                activeOwner(),
                title,
                header,
                "Repositorio: " + sourceRoot.toAbsolutePath() + "\n"
                        + SourceRepositoryPracticalScopePolicy.USER_GUIDANCE);
    }

    private Window activeOwner() {
        return Window.getWindows().stream()
                .filter(Window::isShowing)
                .filter(Window::isFocused)
                .findFirst()
                .orElseGet(() -> Window.getWindows().stream()
                        .filter(Window::isShowing)
                        .findFirst()
                        .orElse(null));
    }

    private boolean submit(Task<?> task, OperationProgressDialog progress) {
        if (!activeTask.compareAndSet(null, task)) {
            context.shellState().updateStatus("Ya hay una importación desde código en progreso.");
            return false;
        }
        progress.bind(task);
        progress.show();
        executor.execute(task);
        return true;
    }

    private void finishTask(Task<?> task, OperationProgressDialog progress) {
        activeTask.compareAndSet(task, null);
        progress.close();
    }

    private boolean operationActive() {
        Task<?> task = activeTask.get();
        return task != null && !task.isDone();
    }

    private static final class ImportThreadFactory implements ThreadFactory {
        @Override
        public Thread newThread(Runnable action) {
            Thread thread = new Thread(action, "dms-source-import-worker");
            thread.setDaemon(true);
            return thread;
        }
    }

    private static final class PreviewThreadFactory implements ThreadFactory {
        @Override
        public Thread newThread(Runnable action) {
            Thread thread = new Thread(action, "dms-source-preview-worker");
            thread.setDaemon(true);
            return thread;
        }
    }
}
