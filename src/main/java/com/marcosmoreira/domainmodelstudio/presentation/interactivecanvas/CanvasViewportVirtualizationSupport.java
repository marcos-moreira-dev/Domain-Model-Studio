package com.marcosmoreira.domainmodelstudio.presentation.interactivecanvas;

import com.marcosmoreira.domainmodelstudio.presentation.diagramcanvas.ZoomableDiagramSurface;
import javafx.application.Platform;
import javafx.geometry.Bounds;

/** Mantiene la materialización virtual sincronizada con el viewport sin reconstruir el modelo. */
final class CanvasViewportVirtualizationSupport {

    private final InteractiveCanvasAdapter adapter;
    private final ZoomableDiagramSurface surface;
    private final Runnable refreshViewportOnly;
    private boolean refreshQueued;

    CanvasViewportVirtualizationSupport(
            InteractiveCanvasAdapter adapter,
            ZoomableDiagramSurface surface,
            Runnable refreshViewportOnly
    ) {
        this.adapter = adapter;
        this.surface = surface;
        this.refreshViewportOnly = refreshViewportOnly;
        if (adapter instanceof CanvasVirtualizationPort) {
            surface.onViewportChanged(this::requestRefresh);
        }
    }

    Bounds semanticContentBounds() {
        CanvasBounds bounds = adapter.contentBounds();
        return new javafx.geometry.BoundingBox(
                surface.config().contentOriginX() + bounds.x(),
                surface.config().contentOriginY() + bounds.y(),
                Math.max(1.0, bounds.width()),
                Math.max(1.0, bounds.height()));
    }

    CanvasBounds visibleCanvasBounds() {
        Bounds visibleWorkspace = surface.visibleWorkspaceBounds();
        if (visibleWorkspace.getWidth() <= 2.0 || visibleWorkspace.getHeight() <= 2.0) {
            return adapter.contentBounds();
        }
        return CanvasBounds.of(
                visibleWorkspace.getMinX() - surface.config().contentOriginX(),
                visibleWorkspace.getMinY() - surface.config().contentOriginY(),
                Math.max(1.0, visibleWorkspace.getWidth()),
                Math.max(1.0, visibleWorkspace.getHeight()));
    }

    private void requestRefresh() {
        if (refreshQueued) {
            return;
        }
        refreshQueued = true;
        Platform.runLater(() -> {
            refreshQueued = false;
            refreshViewportOnly.run();
        });
    }
}
