package com.marcosmoreira.domainmodelstudio.presentation.diagramcanvas;

import java.util.ArrayList;
import java.util.List;
import java.util.function.DoubleSupplier;
import javafx.geometry.BoundingBox;
import javafx.geometry.Bounds;
import javafx.scene.control.ScrollPane;

/** Observa pan, zoom y cambios físicos del viewport sin cargar la superficie canónica. */
final class DiagramSurfaceViewportObservationSupport {

    private final ScrollPane scrollPane;
    private final double minZoom;
    private final DoubleSupplier zoomFactor;
    private final DoubleSupplier workspaceWidth;
    private final DoubleSupplier workspaceHeight;
    private final List<Runnable> listeners = new ArrayList<>();

    DiagramSurfaceViewportObservationSupport(
            ScrollPane scrollPane,
            double minZoom,
            DoubleSupplier zoomFactor,
            DoubleSupplier workspaceWidth,
            DoubleSupplier workspaceHeight
    ) {
        this.scrollPane = scrollPane;
        this.minZoom = minZoom;
        this.zoomFactor = zoomFactor;
        this.workspaceWidth = workspaceWidth;
        this.workspaceHeight = workspaceHeight;
        scrollPane.hvalueProperty().addListener((observable, previous, current) -> notifyChanged());
        scrollPane.vvalueProperty().addListener((observable, previous, current) -> notifyChanged());
        scrollPane.viewportBoundsProperty().addListener((observable, previous, current) -> notifyChanged());
    }

    void addListener(Runnable listener) {
        if (listener != null) {
            listeners.add(listener);
        }
    }

    Bounds visibleWorkspaceBounds() {
        double zoom = Math.max(minZoom, zoomFactor.getAsDouble());
        Bounds viewport = scrollPane.getViewportBounds();
        double viewportWidth = Math.max(1.0, viewport.getWidth());
        double viewportHeight = Math.max(1.0, viewport.getHeight());
        double horizontalRange = Math.max(0.0, workspaceWidth.getAsDouble() * zoom - viewportWidth);
        double verticalRange = Math.max(0.0, workspaceHeight.getAsDouble() * zoom - viewportHeight);
        return new BoundingBox(
                scrollPane.getHvalue() * horizontalRange / zoom,
                scrollPane.getVvalue() * verticalRange / zoom,
                viewportWidth / zoom,
                viewportHeight / zoom);
    }

    void notifyChanged() {
        for (Runnable listener : List.copyOf(listeners)) {
            listener.run();
        }
    }
}
