package com.marcosmoreira.domainmodelstudio.presentation.interactivecanvas;

import static org.junit.jupiter.api.Assertions.assertFalse;
import static org.junit.jupiter.api.Assertions.assertNotEquals;
import static org.junit.jupiter.api.Assertions.assertTrue;

import com.marcosmoreira.domainmodelstudio.domain.layout.ConnectorLayout;
import com.marcosmoreira.domainmodelstudio.domain.layout.NodeLayout;
import java.nio.file.Files;
import java.nio.file.Path;
import java.util.List;
import java.util.Map;
import org.junit.jupiter.api.Test;

class UseCasePickingAndLargeCanvasPerformanceTest {

    @Test void collidingConnectorLabelsReceiveDifferentAnchors() {
        InteractiveCanvasNode node = InteractiveCanvasNode.of("n1", "Caso", "use-case");
        InteractiveCanvasModel model = new InteractiveCanvasModel(
                List.of(node), List.of(), Map.of("n1", NodeLayout.at("n1", 300, 300, 180, 80)),
                Map.<String, ConnectorLayout>of(), InteractiveCanvasSelection.empty(), List.of());
        CanvasConnectorLabelCollisionResolver resolver = new CanvasConnectorLabelCollisionResolver();
        resolver.beginPass(model);

        var first = resolver.resolve(new javafx.geometry.Point2D(100, 100), 90, 24);
        var second = resolver.resolve(new javafx.geometry.Point2D(100, 100), 90, 24);

        assertNotEquals(first, second);
    }

    @Test void sourceKeepsUseCaseAboveRelationsAndVirtualizesEveryLargeSpecializedCanvas() throws Exception {
        String nodeFactory = read("CanvasNodeViewFactory.java");
        String surface = read("InteractiveCanvasSurfaceView.java");
        String coordinator = read("InteractiveCanvasRenderCoordinator.java");
        String viewport = read("CanvasViewportVirtualizationSupport.java");
        String overview = read("CanvasOverviewConnectorRenderer.java");
        String planner = read("CanvasViewportVirtualizationPlanner.java");

        assertTrue(nodeFactory.contains("new Ellipse(bounds.width() / 2.0"));
        assertTrue(surface.contains("connectorNodes.add(label)"));
        assertFalse(surface.contains("overlays.add(label)"));
        assertTrue(coordinator.contains(": CanvasVirtualizationSettings.specializedCanvasDefaults()"));
        assertTrue(viewport.contains("surface.onViewportChanged(this::requestRefresh)"));
        assertTrue(surface.contains("surface.zoomFactor() < 0.55"));
        assertTrue(overview.contains("new Polyline()"));
        assertTrue(overview.contains("CacheHint.SPEED"));
        assertTrue(planner.contains("priorityConnectorIds"));
    }

    private static String read(String name) throws Exception {
        return Files.readString(Path.of(
                "src/main/java/com/marcosmoreira/domainmodelstudio/presentation/interactivecanvas/" + name));
    }
}
