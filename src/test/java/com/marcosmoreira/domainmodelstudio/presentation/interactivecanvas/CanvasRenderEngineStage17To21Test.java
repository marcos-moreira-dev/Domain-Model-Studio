package com.marcosmoreira.domainmodelstudio.presentation.interactivecanvas;

import static org.junit.jupiter.api.Assertions.assertTrue;
import static org.junit.jupiter.api.Assertions.assertFalse;

import java.nio.file.Files;
import java.nio.file.Path;
import org.junit.jupiter.api.Test;

class CanvasRenderEngineStage17To21Test {

    @Test void statusMessagesExposePlanningNodesRelationsAndCompletion() {
        assertTrue(CanvasRenderStatusReporter.messageFor(
                CanvasRenderMetricsSnapshot.planning(500, 5_000)).contains("Preparando diagrama"));
        CanvasRenderMetricsSnapshot relations = new CanvasRenderMetricsSnapshot(
                4, 3.0, 7.0, 500, 5_000, 100, 1_000,
                100, 240, 760, 20, CanvasVirtualizationLevelOfDetail.BALANCED);
        assertTrue(CanvasRenderStatusReporter.messageFor(relations)
                .contains("Renderizando relaciones 240/1000"));
        CanvasRenderMetricsSnapshot complete = new CanvasRenderMetricsSnapshot(
                8, 2.0, 7.0, 500, 5_000, 100, 1_000,
                100, 1_000, 0, 50, CanvasVirtualizationLevelOfDetail.BALANCED);
        assertTrue(CanvasRenderStatusReporter.messageFor(complete).contains("Diagrama listo"));
    }

    @Test void sourceUsesCancelableBackgroundPlanningDeferredCommitAndOverviewTiles() throws Exception {
        String planner = read("CanvasBackgroundRenderPlanner.java");
        String coordinator = read("InteractiveCanvasRenderCoordinator.java");
        String tiles = read("CanvasOverviewConnectorTileRenderer.java");

        assertTrue(planner.contains("Executors.newFixedThreadPool"));
        assertTrue(planner.contains("pending.cancel(true)"));
        assertTrue(planner.contains("Platform.runLater"));
        assertTrue(coordinator.contains("if (!session.committed)"));
        assertTrue(coordinator.contains("CanvasOverviewConnectorTileRenderer.render"));
        assertTrue(tiles.contains("MAX_TILE_PIXELS"));
        assertTrue(tiles.contains("new Scale(1.0 / rasterScale"));
        assertTrue(tiles.contains("prepareRoutes(connectors, model, routeCache, emphasisPort)"));
        assertFalse(tiles.contains("canvas.setCache(true)"));
        assertTrue(tiles.contains("MAX_TILES"));
    }

    private static String read(String name) throws Exception {
        return Files.readString(Path.of(
                "src/main/java/com/marcosmoreira/domainmodelstudio/presentation/interactivecanvas/" + name));
    }
}
