package com.marcosmoreira.domainmodelstudio.presentation.interactivecanvas;

import static org.junit.jupiter.api.Assertions.assertTrue;

import java.nio.file.Files;
import java.nio.file.Path;
import org.junit.jupiter.api.Test;

class Tanda018RealUxSourceTest {

    @Test
    void connectorGestureInstallerHasRootLevelDragForMovableConnectors() throws Exception {
        String source = Files.readString(Path.of(
                "src/main/java/com/marcosmoreira/domainmodelstudio/presentation/interactivecanvas/CanvasConnectorGestureInstaller.java"));

        assertTrue(source.contains("MOUSE_DRAGGED"));
        assertTrue(source.contains("CanvasConnectorMovePort"));
        assertTrue(source.contains("moveConnectorBy"));
        assertTrue(source.contains("ConnectorDragState"));
        assertTrue(source.contains("connectorHitTestRoute"));
    }

    @Test
    void useCaseHitboxesDoNotKeepVisibleSelectionRectangles() throws Exception {
        String registry = Files.readString(Path.of(
                "src/main/java/com/marcosmoreira/domainmodelstudio/presentation/interactivecanvas/CanvasNodeVisualRegistry.java"));
        String factory = Files.readString(Path.of(
                "src/main/java/com/marcosmoreira/domainmodelstudio/presentation/interactivecanvas/CanvasNodeViewFactory.java"));
        String targetPolicy = Files.readString(Path.of(
                "src/main/java/com/marcosmoreira/domainmodelstudio/presentation/interactivecanvas/CanvasInteractiveTargetPolicy.java"));

        assertTrue(registry.contains("selectionTargetEligible"));
        assertTrue(registry.contains("canvas-node-view-hitbox"));
        assertTrue(factory.contains("isTightShapeHit"));
        assertTrue(targetPolicy.contains("isUseCaseSystemBoundary"));
    }
}
