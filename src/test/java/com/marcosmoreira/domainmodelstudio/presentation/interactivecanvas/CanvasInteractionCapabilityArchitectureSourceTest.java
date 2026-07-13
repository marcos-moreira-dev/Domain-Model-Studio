package com.marcosmoreira.domainmodelstudio.presentation.interactivecanvas;

import static org.junit.jupiter.api.Assertions.assertTrue;

import java.nio.charset.StandardCharsets;
import java.nio.file.Files;
import java.nio.file.Path;
import org.junit.jupiter.api.Test;

/** Guardarraíl transversal: picking y arrastre dependen de semántica/capacidades reales. */
class CanvasInteractionCapabilityArchitectureSourceTest {

    @Test
    void decoratedAdaptersMustBeUnwrappedBeforeOptionalCapabilitiesAreResolved() throws Exception {
        String resolver = read("CanvasInteractionCapabilityResolver.java");
        assertTrue(resolver.contains("while (current instanceof VisualCommentCanvasAdapter comments)"));
        assertTrue(resolver.contains("current = comments.delegate()"));
        assertTrue(resolver.contains("actual instanceof CanvasConnectorHitTestPort"));
        assertTrue(resolver.contains("actual instanceof CanvasLivePreviewPort"));
    }

    @Test
    void semanticTargetsMustProtectNodesAndHandlesFromConnectorPicking() throws Exception {
        String policy = read("CanvasInteractiveTargetPolicy.java");
        String nodeFactory = read("CanvasNodeViewFactory.java");
        String surface = read("InteractiveCanvasSurfaceView.java");
        assertTrue(policy.contains("semanticKind.blocksConnectorPicking()"));
        assertTrue(nodeFactory.contains("CanvasInteractionTargetKind.NODE"));
        assertTrue(surface.contains("CanvasInteractionTargetKind.CONNECTOR"));
    }

    @Test
    void useCaseShapePickingMustSurviveGestureInstallation() throws Exception {
        String factory = read("CanvasNodeViewFactory.java");
        String coordinator = read("CanvasNodeInteractionCoordinator.java");
        assertTrue(factory.contains("root.setPickOnBounds(false)"));
        assertTrue(factory.contains("Ellipse ellipseHitBox"));
        assertTrue(coordinator.contains("if (handleOnlyDrag(rendered))"));
    }

    private static String read(String file) throws Exception {
        Path directory = Path.of("src/main/java/com/marcosmoreira/domainmodelstudio/presentation/interactivecanvas");
        return Files.readString(directory.resolve(file), StandardCharsets.UTF_8);
    }
}
