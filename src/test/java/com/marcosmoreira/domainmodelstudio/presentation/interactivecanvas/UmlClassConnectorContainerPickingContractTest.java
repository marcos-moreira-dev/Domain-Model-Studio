package com.marcosmoreira.domainmodelstudio.presentation.interactivecanvas;

import static org.junit.jupiter.api.Assertions.assertFalse;
import static org.junit.jupiter.api.Assertions.assertTrue;

import java.io.IOException;
import java.nio.file.Files;
import java.nio.file.Path;
import org.junit.jupiter.api.Test;

/** Regresión: una relación UML debe poder seleccionarse dentro de su módulo. */
class UmlClassConnectorContainerPickingContractTest {

    @Test
    void containerBackgroundAllowsConnectorPickingWithoutWeakeningNormalNodes() {
        assertFalse(CanvasInteractionTargetKind.CONTAINER_BACKGROUND.blocksConnectorPicking());
        assertTrue(CanvasInteractionTargetKind.NODE.blocksConnectorPicking());
    }

    @Test
    void containerHitboxHasAStableSemanticRole() throws IOException {
        String factory = read("CanvasNodeViewFactory.java");
        String policy = read("CanvasInteractiveTargetPolicy.java");

        assertTrue(factory.contains("CanvasInteractionTargetKind.CONTAINER_BACKGROUND"));
        assertTrue(policy.contains("allowsConnectorGesture"));
        assertTrue(policy.contains("== CanvasInteractionTargetKind.CONTAINER_BACKGROUND"));
    }

    @Test
    void geometricConnectorGestureAcceptsContainerAndWaitsForClick() throws IOException {
        String installer = read("CanvasConnectorGestureInstaller.java");

        assertTrue(installer.contains("isConnectorGestureTarget"));
        assertTrue(installer.contains("targetPolicy.allowsConnectorGesture(target)"));
        assertTrue(installer.contains("No reconstruir durante press"),
                "El doble clic debe sobrevivir cuando el primer target es el hitbox de un módulo.");
    }

    @Test
    void projectedUmlRouteCanKeepItsManualBendPointOverride() throws IOException {
        String adapter = Files.readString(Path.of(
                "src/main/java/com/marcosmoreira/domainmodelstudio/presentation/umlclass/UmlClassCanvasAdapter.java"));
        String editor = Files.readString(Path.of(
                "src/main/java/com/marcosmoreira/domainmodelstudio/presentation/umlclass/UmlClassBendPointBatchEditor.java"));

        assertTrue(adapter.contains("Optional<ConnectorLayout> projectedOverride"));
        assertTrue(adapter.contains("if (projectedOverride.isPresent()) return projectedOverride"));
        assertTrue(adapter.contains("UmlClassBendPointBatchEditor"));
        assertTrue(editor.contains("withoutConnector(removal)"),
                "Al quitar todos los puntos de una proyección debe volver el enrutado automático.");
    }

    @Test
    void singleClickSelectionSurvivesInspectorSynchronizationAndExposesExistingHandles() throws IOException {
        String adapter = Files.readString(Path.of(
                "src/main/java/com/marcosmoreira/domainmodelstudio/presentation/umlclass/UmlClassCanvasAdapter.java"));
        String handles = read("CanvasBendPointHandleRenderer.java");

        assertTrue(adapter.contains("CanvasConnectorSelectionSyncGuard"));
        assertTrue(adapter.contains("connectorSelectionSyncGuard.remember(propertySelectionFingerprint())"));
        assertTrue(adapter.contains("connectorSelectionSyncGuard.preserves(propertyFingerprint"));
        assertTrue(handles.contains("handle.setOnMousePressed"));
        assertTrue(handles.contains("handle.setOnMouseDragged"));
    }

    private static String read(String file) throws IOException {
        return Files.readString(Path.of(
                "src/main/java/com/marcosmoreira/domainmodelstudio/presentation/interactivecanvas", file));
    }
}
