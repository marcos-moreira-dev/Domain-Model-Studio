package com.marcosmoreira.domainmodelstudio.presentation.interactivecanvas;

import com.marcosmoreira.domainmodelstudio.presentation.diagramcanvas.ZoomableDiagramSurface;
import javafx.animation.AnimationTimer;
import javafx.geometry.BoundingBox;
import javafx.geometry.Bounds;
import javafx.geometry.Point2D;
import javafx.scene.Parent;
import javafx.scene.control.ScrollPane;
import javafx.scene.input.MouseButton;
import javafx.scene.input.MouseEvent;

/** Desplaza el viewport mientras un gesto primario sostenido alcanza sus bordes. */
final class CanvasDragAutoScroller {
    private static final double EDGE_ZONE = 58.0;
    private static final double MAX_SPEED = 760.0;
    private static final double WORKSPACE_MARGIN = 360.0;

    private final ZoomableDiagramSurface surface;
    private final ScrollPane scrollPane;
    private final AnimationTimer timer;
    private double sceneX;
    private double sceneY;
    private long previousFrame;
    private boolean active;

    private CanvasDragAutoScroller(ZoomableDiagramSurface surface, ScrollPane scrollPane) {
        this.surface = surface;
        this.scrollPane = scrollPane;
        this.timer = new AnimationTimer() {
            @Override public void handle(long now) { scrollFrame(now); }
        };
    }

    static void install(ZoomableDiagramSurface surface) {
        Parent root = surface.root();
        if (!(root instanceof ScrollPane scrollPane)) return;
        CanvasDragAutoScroller scroller = new CanvasDragAutoScroller(surface, scrollPane);
        // Solo el gesto que nace dentro del contenido activa el autoscroll. Si se escucha
        // sobre toda la ScrollPane, arrastrar la barra horizontal (borde inferior) activa el
        // eje vertical y la barra vertical (borde derecho) activa el eje horizontal.
        javafx.scene.Node gestureTarget = surface.workspaceRoot();
        gestureTarget.addEventFilter(MouseEvent.MOUSE_DRAGGED, event -> {
            if (!event.isPrimaryButtonDown()) return;
            scroller.update(event.getSceneX(), event.getSceneY());
        });
        gestureTarget.addEventFilter(MouseEvent.MOUSE_RELEASED, event -> {
            if (event.getButton() == MouseButton.PRIMARY) scroller.stop();
        });
    }

    private void update(double sceneX, double sceneY) {
        this.sceneX = sceneX;
        this.sceneY = sceneY;
        if (active) return;
        active = true;
        previousFrame = 0L;
        timer.start();
    }

    private void scrollFrame(long now) {
        if (!active) return;
        Point2D local = scrollPane.sceneToLocal(sceneX, sceneY);
        Bounds viewport = scrollPane.getViewportBounds();
        double horizontalIntent = edgeIntent(local.getX(), viewport.getWidth());
        double verticalIntent = edgeIntent(local.getY(), viewport.getHeight());
        if (Math.abs(horizontalIntent) < 0.001 && Math.abs(verticalIntent) < 0.001) {
            previousFrame = now;
            return;
        }
        expandWorkspace(horizontalIntent, verticalIntent);
        double elapsed = previousFrame == 0L ? 1.0 / 60.0
                : Math.min(0.05, Math.max(0.0, (now - previousFrame) / 1_000_000_000.0));
        previousFrame = now;
        moveScrollbars(horizontalIntent * MAX_SPEED * elapsed, verticalIntent * MAX_SPEED * elapsed);
    }

    private void expandWorkspace(double horizontalIntent, double verticalIntent) {
        boolean extendRight = horizontalIntent > 0.0 && scrollPane.getHvalue() >= 0.985;
        boolean extendBottom = verticalIntent > 0.0 && scrollPane.getVvalue() >= 0.985;
        if (!extendRight && !extendBottom) return;
        Point2D point = surface.coordinates().sceneToWorkspace(sceneX, sceneY);
        double width = extendRight ? WORKSPACE_MARGIN : 1.0;
        double height = extendBottom ? WORKSPACE_MARGIN : 1.0;
        surface.ensureWorkspaceContains(new BoundingBox(
                Math.max(0.0, point.getX()), Math.max(0.0, point.getY()), width, height));
    }

    private void moveScrollbars(double deltaX, double deltaY) {
        Bounds viewport = scrollPane.getViewportBounds();
        Bounds content = scrollPane.getContent().getBoundsInLocal();
        double horizontalRange = Math.max(1.0, content.getWidth() - viewport.getWidth());
        double verticalRange = Math.max(1.0, content.getHeight() - viewport.getHeight());
        scrollPane.setHvalue(clamp01(scrollPane.getHvalue() + deltaX / horizontalRange));
        scrollPane.setVvalue(clamp01(scrollPane.getVvalue() + deltaY / verticalRange));
    }

    private void stop() {
        active = false;
        previousFrame = 0L;
        timer.stop();
    }

    static double edgeIntent(double position, double extent) {
        if (extent <= 0.0) return 0.0;
        if (position < EDGE_ZONE) return -ease((EDGE_ZONE - position) / EDGE_ZONE);
        if (position > extent - EDGE_ZONE) return ease((position - extent + EDGE_ZONE) / EDGE_ZONE);
        return 0.0;
    }

    private static double ease(double value) {
        double clamped = Math.max(0.0, Math.min(1.0, value));
        return clamped * clamped;
    }

    private static double clamp01(double value) { return Math.max(0.0, Math.min(1.0, value)); }
}
