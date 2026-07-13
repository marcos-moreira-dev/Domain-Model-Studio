package com.marcosmoreira.domainmodelstudio.presentation.interactivecanvas;

import com.marcosmoreira.domainmodelstudio.presentation.diagramcanvas.ZoomableDiagramSurface;
import javafx.animation.PauseTransition;
import javafx.geometry.Bounds;
import javafx.scene.CacheHint;
import javafx.scene.Node;
import javafx.util.Duration;

/** Mantiene la materialización virtual sincronizada con el viewport sin reconstruir el modelo. */
final class CanvasViewportVirtualizationSupport {

    private static final double OVERVIEW_TILE_ZOOM = 0.55;

    private final InteractiveCanvasAdapter adapter;
    private final CanvasInteractionCapabilities interactionCapabilities;
    private final ZoomableDiagramSurface surface;
    private final Runnable refreshViewportOnly;
    private final PauseTransition viewportSettled = new PauseTransition(Duration.millis(85));

    CanvasViewportVirtualizationSupport(
            InteractiveCanvasAdapter adapter,
            CanvasInteractionCapabilities interactionCapabilities,
            ZoomableDiagramSurface surface,
            Runnable refreshViewportOnly
    ) {
        this.adapter = adapter;
        this.interactionCapabilities = interactionCapabilities;
        this.surface = surface;
        this.refreshViewportOnly = refreshViewportOnly;
        viewportSettled.setOnFinished(event -> {
            leaveFastViewportMode();
            refreshViewportOnly.run();
        });
        surface.onViewportChanged(this::requestRefresh);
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
        enterFastViewportMode();
        viewportSettled.playFromStart();
    }

    private void enterFastViewportMode() {
        // Los mosaicos de overview ya son raster. Cachear además la capa completa crea
        // una segunda RTTexture enorme en D3D cuando el viewport lógico crece al alejarse.
        cacheForTransform(surface.layers().connectorLayer(), surface.zoomFactor() >= OVERVIEW_TILE_ZOOM);
        surface.layers().connectorLayer().setMouseTransparent(true);
    }

    private void leaveFastViewportMode() {
        cacheForTransform(surface.layers().connectorLayer(), false);
        boolean lineHitTesting = interactionCapabilities.connectorPickMode()
                == CanvasInteractionCapabilities.ConnectorPickMode.DIRECT_LINE;
        surface.layers().connectorLayer().setMouseTransparent(!lineHitTesting);
    }

    private static void cacheForTransform(Node layer, boolean enabled) {
        layer.setCache(enabled);
        layer.setCacheHint(enabled ? CacheHint.SPEED : CacheHint.DEFAULT);
    }
}
