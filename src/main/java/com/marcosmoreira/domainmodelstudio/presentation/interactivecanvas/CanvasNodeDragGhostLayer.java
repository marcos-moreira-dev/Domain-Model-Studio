package com.marcosmoreira.domainmodelstudio.presentation.interactivecanvas;

import com.marcosmoreira.domainmodelstudio.domain.layout.NodeLayout;
import java.util.LinkedHashSet;
import java.util.Set;
import javafx.scene.Group;
import javafx.scene.paint.Color;
import javafx.scene.shape.Ellipse;
import javafx.scene.shape.Rectangle;
import javafx.scene.shape.Shape;

/** Fantasma geométrico barato: el modelo real solo cambia al soltar el gesto. */
final class CanvasNodeDragGhostLayer {

    private final InteractiveCanvasAdapter adapter;
    private final Group host;
    private final Group ghost = new Group();
    private Set<String> activeNodeIds = Set.of();

    CanvasNodeDragGhostLayer(InteractiveCanvasAdapter adapter, Group host) {
        this.adapter = java.util.Objects.requireNonNull(adapter, "adapter");
        this.host = java.util.Objects.requireNonNull(host, "host");
        ghost.setManaged(false);
        ghost.setMouseTransparent(true);
    }

    void show(String draggedNodeId, double deltaX, double deltaY) {
        Set<String> nodeIds = nodeIds(draggedNodeId);
        if (!nodeIds.equals(activeNodeIds)) rebuild(nodeIds);
        ghost.setTranslateX(deltaX);
        ghost.setTranslateY(deltaY);
    }

    void clear() {
        host.getChildren().remove(ghost);
        ghost.getChildren().clear();
        ghost.setTranslateX(0.0);
        ghost.setTranslateY(0.0);
        activeNodeIds = Set.of();
    }

    private void rebuild(Set<String> nodeIds) {
        ghost.getChildren().clear();
        for (InteractiveCanvasNode node : adapter.nodes()) {
            if (!nodeIds.contains(node.id())) continue;
            adapter.layoutForNode(node.id()).map(layout -> shape(node, layout)).ifPresent(ghost.getChildren()::add);
        }
        activeNodeIds = Set.copyOf(nodeIds);
        if (!host.getChildren().contains(ghost)) host.getChildren().add(ghost);
    }

    private Shape shape(InteractiveCanvasNode node, NodeLayout layout) {
        Shape shape;
        if (node.kind().toLowerCase(java.util.Locale.ROOT).contains("use-case")) {
            shape = new Ellipse(layout.x() + layout.width() / 2.0, layout.y() + layout.height() / 2.0,
                    layout.width() / 2.0, layout.height() / 2.0);
        } else {
            Rectangle rectangle = new Rectangle(layout.x(), layout.y(), layout.width(), layout.height());
            rectangle.setArcWidth(12.0);
            rectangle.setArcHeight(12.0);
            shape = rectangle;
        }
        shape.setFill(Color.web("#2E6EB5", 0.20));
        shape.setStroke(Color.web("#2E6EB5", 0.88));
        shape.setStrokeWidth(2.0);
        shape.getStrokeDashArray().setAll(8.0, 5.0);
        shape.getStyleClass().add("interactive-canvas-node-drag-ghost");
        return shape;
    }

    private Set<String> nodeIds(String draggedNodeId) {
        Set<String> selected = adapter.selection().selectedNodeIds();
        if (adapter instanceof CanvasDragPreviewPort port) {
            return Set.copyOf(port.previewNodeIdsForDraggedNode(draggedNodeId, selected));
        }
        if (selected != null && selected.contains(draggedNodeId)) return new LinkedHashSet<>(selected);
        return draggedNodeId == null || draggedNodeId.isBlank() ? Set.of() : Set.of(draggedNodeId);
    }
}
