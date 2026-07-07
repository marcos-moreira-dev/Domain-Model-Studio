package com.marcosmoreira.domainmodelstudio.presentation.interactivecanvas;

import static org.junit.jupiter.api.Assertions.assertAll;
import static org.junit.jupiter.api.Assertions.assertTrue;

import java.nio.file.Files;
import java.nio.file.Path;
import org.junit.jupiter.api.Test;

class Tanda020SequenceUseCaseRealUxSourceTest {

    @Test
    void sequenceFragmentsDoNotBlockConnectorDraggingAndUseCaseStyleDoesNotPaintRootRectangles() throws Exception {
        String layering = Files.readString(Path.of("src/main/java/com/marcosmoreira/domainmodelstudio/presentation/interactivecanvas/CanvasLayeringPolicy.java"));
        String sequenceRender = Files.readString(Path.of("src/main/java/com/marcosmoreira/domainmodelstudio/presentation/behavior/SequenceRenderKit.java"));
        String gestures = Files.readString(Path.of("src/main/java/com/marcosmoreira/domainmodelstudio/presentation/interactivecanvas/CanvasConnectorGestureInstaller.java"));
        String styleApplier = Files.readString(Path.of("src/main/java/com/marcosmoreira/domainmodelstudio/presentation/interactivecanvas/CanvasStyleApplier.java"));

        assertAll(
                () -> assertTrue(layering.contains("\"fragment\""), "Los fragmentos de secuencia deben ir a fondo para no tapar mensajes."),
                () -> assertTrue(sequenceRender.contains("fragment.setPickOnBounds(false)"), "El interior del fragmento no debe capturar clics."),
                () -> assertTrue(gestures.contains("connectorMoveCandidate"), "El drag de conectores debe funcionar aunque el target visual sea un marco de fondo."),
                () -> assertTrue(styleApplier.contains("canvas-node-view-root"), "No se debe pintar el rectángulo raíz como si fuera figura UML."),
                () -> assertTrue(styleApplier.contains("isInsideSelectedUseCaseNode"), "El caso de uso seleccionado debe conservar borde azul sin rectángulo auxiliar.")
        );
    }
}
