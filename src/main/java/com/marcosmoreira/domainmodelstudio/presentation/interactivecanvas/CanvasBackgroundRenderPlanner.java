package com.marcosmoreira.domainmodelstudio.presentation.interactivecanvas;

import java.util.Objects;
import java.util.concurrent.ExecutorService;
import java.util.concurrent.Executors;
import java.util.concurrent.Future;
import java.util.concurrent.ThreadFactory;
import java.util.function.Consumer;
import javafx.application.Platform;

/** Planifica la ventana materializable fuera del hilo JavaFX y descarta generaciones obsoletas. */
final class CanvasBackgroundRenderPlanner {

    private static final int WORKERS = Math.max(1,
            Math.min(4, Runtime.getRuntime().availableProcessors() - 1));
    private static final ExecutorService EXECUTOR = Executors.newFixedThreadPool(WORKERS, daemonFactory());
    private final CanvasViewportVirtualizationPlanner virtualizationPlanner;
    private Future<?> pending;

    CanvasBackgroundRenderPlanner(CanvasViewportVirtualizationPlanner virtualizationPlanner) {
        this.virtualizationPlanner = Objects.requireNonNull(virtualizationPlanner, "virtualizationPlanner");
    }

    synchronized void submit(
            long generation,
            InteractiveCanvasModel model,
            CanvasBounds viewport,
            double zoom,
            CanvasVirtualizationSettings settings,
            Consumer<PlannedGeneration> onSuccess,
            Consumer<Throwable> onFailure
    ) {
        Objects.requireNonNull(model, "model");
        cancelPending();
        pending = EXECUTOR.submit(() -> {
            try {
                CanvasVirtualizationPlan plan = virtualizationPlanner.plan(model, viewport, zoom, settings);
                if (Thread.currentThread().isInterrupted()) return;
                Platform.runLater(() -> onSuccess.accept(new PlannedGeneration(generation, model, plan)));
            } catch (Throwable throwable) {
                if (Thread.currentThread().isInterrupted()) return;
                Platform.runLater(() -> onFailure.accept(throwable));
            }
        });
    }

    synchronized void cancelPending() {
        if (pending != null) pending.cancel(true);
        pending = null;
    }

    private static ThreadFactory daemonFactory() {
        return runnable -> {
            Thread thread = new Thread(runnable, "dms-canvas-render-planner");
            thread.setDaemon(true);
            thread.setPriority(Math.max(Thread.MIN_PRIORITY, Thread.NORM_PRIORITY - 1));
            return thread;
        };
    }

    record PlannedGeneration(long generation, InteractiveCanvasModel model, CanvasVirtualizationPlan plan) {
    }
}
