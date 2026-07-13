package com.marcosmoreira.domainmodelstudio.presentation.diagramcanvas;

import javafx.geometry.Point2D;
import javafx.scene.control.ScrollPane;
import javafx.scene.input.ScrollEvent;
import javafx.animation.PauseTransition;
import javafx.util.Duration;

/** Gestos y comandos de zoom para una superficie canónica. */
public final class DiagramSurfaceZoomController {

    private final ScrollPane scrollPane;
    private final DiagramSurfaceViewportController viewportController;
    private final DiagramSurfaceConfig config;
    private final Runnable viewportAdjustmentListener;
    private final PauseTransition wheelZoomCommit = new PauseTransition(Duration.millis(95));
    private double pendingZoom = Double.NaN;
    private double pendingViewportX;
    private double pendingViewportY;

    DiagramSurfaceZoomController(
            ScrollPane scrollPane,
            DiagramSurfaceViewportController viewportController,
            DiagramSurfaceConfig config,
            Runnable viewportAdjustmentListener
    ) {
        this.scrollPane = scrollPane;
        this.viewportController = viewportController;
        this.config = config;
        this.viewportAdjustmentListener = viewportAdjustmentListener == null ? () -> { } : viewportAdjustmentListener;
        wheelZoomCommit.setOnFinished(event -> commitPendingWheelZoom());
    }

    public void install() {
        scrollPane.addEventFilter(ScrollEvent.SCROLL, this::handleScroll);
    }

    public void zoomIn() {
        cancelPendingWheelZoom();
        viewportAdjustmentListener.run();
        viewportController.setZoomAtViewportCenter(viewportController.zoomFactor() * config.zoomStep());
    }

    public void zoomOut() {
        cancelPendingWheelZoom();
        viewportAdjustmentListener.run();
        viewportController.setZoomAtViewportCenter(viewportController.zoomFactor() / config.zoomStep());
    }

    public void resetZoom() {
        cancelPendingWheelZoom();
        viewportAdjustmentListener.run();
        viewportController.setZoomAtViewportCenter(1.0);
    }

    private void handleScroll(ScrollEvent event) {
        if (Math.abs(event.getDeltaY()) < 0.01) {
            return;
        }
        Point2D viewportPoint = scrollPane.sceneToLocal(event.getSceneX(), event.getSceneY());
        double factor = event.getDeltaY() > 0 ? config.zoomStep() : 1.0 / config.zoomStep();
        double baseZoom = Double.isFinite(pendingZoom) ? pendingZoom : viewportController.zoomFactor();
        pendingZoom = baseZoom * factor;
        pendingViewportX = viewportPoint.getX();
        pendingViewportY = viewportPoint.getY();
        wheelZoomCommit.playFromStart();
        event.consume();
    }

    private void commitPendingWheelZoom() {
        if (!Double.isFinite(pendingZoom)) {
            return;
        }
        double zoom = pendingZoom;
        pendingZoom = Double.NaN;
        viewportAdjustmentListener.run();
        viewportController.setZoomAtViewportPoint(zoom, pendingViewportX, pendingViewportY);
    }

    private void cancelPendingWheelZoom() {
        wheelZoomCommit.stop();
        pendingZoom = Double.NaN;
    }
}
