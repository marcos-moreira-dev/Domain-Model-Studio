package com.marcosmoreira.domainmodelstudio.presentation.interactivecanvas;

import javafx.scene.shape.Rectangle;

/** Configura el rectángulo transversal de selección por área. */
final class CanvasSelectionOverlayConfigurer {
    private CanvasSelectionOverlayConfigurer() { }

    static void configure(Rectangle selectionRectangle) {
        selectionRectangle.getStyleClass().addAll(
                "interactive-canvas-selection-rectangle",
                "diagram-surface-selection-rectangle");
        selectionRectangle.setManaged(false);
        selectionRectangle.setVisible(false);
        selectionRectangle.setMouseTransparent(true);
    }
}
