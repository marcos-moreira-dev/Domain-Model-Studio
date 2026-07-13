package com.marcosmoreira.domainmodelstudio.presentation.interactivecanvas;

import java.util.Objects;
import javafx.geometry.Pos;
import javafx.scene.Node;
import javafx.scene.layout.StackPane;
import javafx.scene.layout.Region;
import javafx.scene.paint.Color;
import javafx.scene.shape.Ellipse;
import javafx.scene.shape.Rectangle;
import javafx.scene.shape.Shape;

/**
 * Ensambla la raíz interactiva de un nodo visual del canvas.
 *
 * <p>Permite que símbolos compuestos —por ejemplo un actor UML formado por
 * cabeza, cuerpo, brazos y piernas— se seleccionen y arrastren como una sola
 * unidad. Las primitivas internas pertenecen al símbolo; la interacción se
 * instala sobre la raíz devuelta por esta fábrica.</p>
 */
public final class CanvasNodeViewFactory {

    public StackPane wrap(
            String id,
            CanvasBounds bounds,
            Node content,
            boolean selected,
            String... styleClasses
    ) {
        Objects.requireNonNull(bounds, "Los límites del nodo no pueden ser null");
        Objects.requireNonNull(content, "El contenido visual del nodo no puede ser null");
        StackPane root = new StackPane();
        root.setAlignment(Pos.CENTER);
        root.setLayoutX(bounds.x());
        root.setLayoutY(bounds.y());
        root.setPrefSize(bounds.width(), bounds.height());
        root.setMinSize(bounds.width(), bounds.height());
        root.setMaxSize(bounds.width(), bounds.height());
        boolean containerLike = isContainerLike(styleClasses);
        boolean tightShapeHit = isTightShapeHit(styleClasses);
        // Las elipses de casos de uso no deben comportarse como rectángulos invisibles:
        // clic fuera de la figura real debe contar como fondo/deselección.
        root.setPickOnBounds(true);
        if (tightShapeHit) {
            root.setPickOnBounds(false);
        }
        root.setUserData(id);
        CanvasInteractionTargetMetadata.mark(root, CanvasInteractionTargetKind.NODE);
        root.getStyleClass().add("canvas-node-view-root");
        for (String styleClass : styleClasses) {
            if (styleClass != null && !styleClass.isBlank()) {
                root.getStyleClass().add(styleClass.strip());
            }
        }
        root.setViewOrder(viewOrderFor(styleClasses));
        if (selected) {
            root.getStyleClass().add("canvas-node-view-selected");
        }

        boolean useCaseEllipseHit = isUseCaseEllipseHit(styleClasses);
        Rectangle hitBox = new Rectangle(bounds.width(), bounds.height());
        hitBox.setFill(Color.TRANSPARENT);
        hitBox.setMouseTransparent(false);
        Shape effectiveHitBox = hitBox;
        if (useCaseEllipseHit) {
            Ellipse ellipseHitBox = new Ellipse(bounds.width() / 2.0, bounds.height() / 2.0,
                    Math.max(18.0, bounds.width() / 2.0 - 6.0),
                    Math.max(12.0, bounds.height() / 2.0 - 8.0));
            ellipseHitBox.setFill(Color.color(0.0, 0.0, 0.0, 0.01));
            ellipseHitBox.setMouseTransparent(false);
            effectiveHitBox = ellipseHitBox;
        }
        effectiveHitBox.setStroke(Color.TRANSPARENT);
        effectiveHitBox.getStyleClass().add("canvas-node-view-hitbox");
        if (containerLike) {
            effectiveHitBox.getStyleClass().add("canvas-node-view-container-hitbox");
            CanvasInteractionTargetMetadata.mark(
                    effectiveHitBox, CanvasInteractionTargetKind.CONTAINER_BACKGROUND);
            StackPane.setAlignment(effectiveHitBox, Pos.TOP_LEFT);
        }
        if (tightShapeHit && !useCaseEllipseHit) {
            effectiveHitBox.setMouseTransparent(true);
        }

        // La interacción se instala en la raíz. Las clases UML participan en picking
        // con todo su contenido; los contenedores mantienen su contenido transparente,
        // pero el hitbox completo permite seleccionar y mover el módulo desde el fondo.
        content.setMouseTransparent(containerLike);
        if (tightShapeHit || !containerLike) {
            content.setMouseTransparent(false);
        }
        if (tightShapeHit && content instanceof Region region) {
            region.setPickOnBounds(false);
        }
        content.getStyleClass().add("canvas-node-view-content");

        root.getChildren().addAll(effectiveHitBox, content);
        return root;
    }

    private static boolean isTightShapeHit(String... styleClasses) {
        if (styleClasses == null) {
            return false;
        }
        for (String styleClass : styleClasses) {
            String normalized = styleClass == null ? "" : styleClass.toLowerCase(java.util.Locale.ROOT);
            if (normalized.contains("behavior-canvas-node-uml-use-case-use-case")
                    || normalized.contains("behavior-canvas-node-uml-use-case-actor")) {
                return true;
            }
        }
        return false;
    }

    private static boolean isUseCaseEllipseHit(String... styleClasses) {
        if (styleClasses == null) return false;
        for (String styleClass : styleClasses) {
            String normalized = styleClass == null ? "" : styleClass.toLowerCase(java.util.Locale.ROOT);
            if (normalized.contains("behavior-canvas-node-uml-use-case-use-case")) return true;
        }
        return false;
    }

    private static double viewOrderFor(String... styleClasses) {
        if (isContainerLike(styleClasses)) {
            return 10.0;
        }
        return 0.0;
    }

    private static boolean isContainerLike(String... styleClasses) {
        if (styleClasses == null) {
            return false;
        }
        for (String styleClass : styleClasses) {
            String normalized = styleClass == null ? "" : styleClass.toLowerCase(java.util.Locale.ROOT);
            if (normalized.contains("module") || normalized.contains("container")
                    || normalized.contains("package") || normalized.contains("group")) {
                return true;
            }
        }
        return false;
    }
}
