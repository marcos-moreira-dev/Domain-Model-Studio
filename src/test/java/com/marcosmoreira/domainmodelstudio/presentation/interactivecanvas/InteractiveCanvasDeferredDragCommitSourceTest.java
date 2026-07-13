package com.marcosmoreira.domainmodelstudio.presentation.interactivecanvas;

import static org.junit.jupiter.api.Assertions.assertFalse;
import static org.junit.jupiter.api.Assertions.assertTrue;

import java.io.IOException;
import java.nio.charset.StandardCharsets;
import java.nio.file.Files;
import java.nio.file.Path;
import org.junit.jupiter.api.Test;

class InteractiveCanvasDeferredDragCommitSourceTest {

    private static final Path NODE_INTERACTION = Path.of(
            "src/main/java/com/marcosmoreira/domainmodelstudio/presentation/interactivecanvas/CanvasNodeInteractionCoordinator.java"
    );
    private static final Path NODE_REGISTRY = Path.of(
            "src/main/java/com/marcosmoreira/domainmodelstudio/presentation/interactivecanvas/CanvasNodeVisualRegistry.java"
    );
    private static final Path UML_CENTER = Path.of(
            "src/main/java/com/marcosmoreira/domainmodelstudio/presentation/umlclass/UmlClassDiagramCenter.java"
    );
    private static final Path CAPABILITIES = Path.of(
            "src/main/java/com/marcosmoreira/domainmodelstudio/presentation/interactivecanvas/CanvasInteractionCapabilityResolver.java"
    );

    @Test
    void allInteractiveDiagramsShouldCommitDeferredWithoutMutatingContainersMidGesture() throws IOException {
        String nodeInteraction = Files.readString(NODE_INTERACTION, StandardCharsets.UTF_8);
        String nodeRegistry = Files.readString(NODE_REGISTRY, StandardCharsets.UTF_8);
        String capabilities = Files.readString(CAPABILITIES, StandardCharsets.UTF_8);

        assertTrue(nodeRegistry.contains("previewNodeDrag"),
                "El registro conserva el soporte de preview JavaFX para compatibilidad con gestos futuros.");
        assertTrue(capabilities.contains("CommitMode commit = CommitMode.ON_RELEASE"),
                "Los contenedores no deben recalcularse mientras cambia el sistema de coordenadas del gesto.");
        assertTrue(nodeInteraction.contains("interactionCapabilities.deferredCommit()"),
                "El modo de commit debe venir de capacidades explícitas, no de condicionales dispersos por tipo.");
        assertTrue(nodeInteraction.contains("commitNodeMove(node.id(), state.dragLayoutAtStart, state.dragTotal);"),
                "El release debe confirmar una sola vez el movimiento diferido.");
        assertTrue(nodeInteraction.contains("connectorPreviewLayer.show"),
                "Las relaciones deben acompañar visualmente el preview sin mutar el proyecto.");
    }

    @Test
    void umlSelectionShouldNotForceCanvasRefreshWhileMouseGestureIsActive() throws IOException {
        String source = Files.readString(UML_CENTER, StandardCharsets.UTF_8);

        assertFalse(source.contains("selectedClassProperty().addListener((observable, previous, current) -> requestCanvasRefresh())"),
                "Seleccionar una clase desde el canvas no debe reconstruir la vista en medio del clic/arrastre.");
        assertFalse(source.contains("selectedModuleProperty().addListener((observable, previous, current) -> requestCanvasRefresh())"),
                "Seleccionar un módulo desde el canvas no debe reconstruir la vista en medio del clic/arrastre.");
    }
}
