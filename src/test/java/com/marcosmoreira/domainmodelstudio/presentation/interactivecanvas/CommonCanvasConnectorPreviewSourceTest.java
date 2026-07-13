package com.marcosmoreira.domainmodelstudio.presentation.interactivecanvas;

import static org.junit.jupiter.api.Assertions.assertTrue;

import java.io.IOException;
import java.nio.file.Files;
import java.nio.file.Path;
import org.junit.jupiter.api.Test;

class CommonCanvasConnectorPreviewSourceTest {

    @Test
    void commonCanvasKeepsConnectorsUnderstandableDuringLiveNodeDrag() throws IOException {
        String coordinator = Files.readString(Path.of(
                "src/main/java/com/marcosmoreira/domainmodelstudio/presentation/interactivecanvas/CanvasNodeInteractionCoordinator.java"));
        String surface = Files.readString(Path.of(
                "src/main/java/com/marcosmoreira/domainmodelstudio/presentation/interactivecanvas/InteractiveCanvasSurfaceView.java"));
        String preview = Files.readString(Path.of(
                "src/main/java/com/marcosmoreira/domainmodelstudio/presentation/interactivecanvas/CanvasConnectorDragPreviewLayer.java"));

        assertTrue(surface.contains("new CanvasConnectorDragPreviewLayer"),
                "La superficie común conserva la capa auxiliar de conectores temporales para compatibilidad visual.");
        assertTrue(coordinator.contains("nodeDragController.dragTo(canvasPoint.getX(), canvasPoint.getY())"),
                "UML Clases debe conservar su ruta viva estable.");
        assertTrue(coordinator.contains("connectorPreviewLayer.show"),
                "Los diagramas especializados deben dibujar conectores temporales sin persistir por píxel.");
        assertTrue(coordinator.contains("refreshPreservingViewport.run()"),
                "El canvas debe refrescar conectores y labels mientras el nodo se desplaza.");
        assertTrue(coordinator.contains("connectorPreviewLayer.clear()"),
                "El preview diferido debe limpiarse al cerrar el gesto.");
        assertTrue(preview.contains("CanvasConnectorGeometry.edgeToEdgePoints"),
                "La capa auxiliar debe conservar la misma geometría básica de conectores del canvas común.");
        assertTrue(preview.contains("layout.translatedBy(deltaX, deltaY)"),
                "El cálculo auxiliar debe poder usar layouts temporales desplazados si se reactiva el preview diferido.");
    }
}
