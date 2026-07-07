package com.marcosmoreira.domainmodelstudio.application.export;

import static org.junit.jupiter.api.Assertions.assertFalse;
import static org.junit.jupiter.api.Assertions.assertTrue;

import java.nio.charset.StandardCharsets;
import java.nio.file.Files;
import java.nio.file.Path;
import org.junit.jupiter.api.Test;

class Tanda065GiantRasterExportSourceContractTest {

    @Test
    void allRasterRoutesShouldPlanMemoryAndUseSharedTiledExporter() throws Exception {
        String interactive = source("presentation/interactivecanvas/InteractiveCanvasPngExporter.java");
        String conceptual = source("presentation/canvas/CanvasPngExporter.java");
        String matrix = source("presentation/exportable/MatrixSnapshotExporter.java");
        String tiled = source("presentation/exportable/TiledJavaFxPngExporter.java");

        assertTrue(interactive.contains("RasterExportPlanningPolicy"));
        assertTrue(conceptual.contains("RasterExportPlanningPolicy"));
        assertTrue(matrix.contains("RasterExportPlanningPolicy"));
        assertTrue(interactive.contains("TiledJavaFxPngExporter"));
        assertTrue(conceptual.contains("TiledJavaFxPngExporter"));
        assertTrue(matrix.contains("TiledJavaFxPngExporter"));
        assertTrue(tiled.contains("StreamingPngWriter"));
        assertTrue(tiled.contains("plan.tileHeight()"));
        assertFalse(interactive.contains("assertReasonableSnapshotSize"));
    }

    private static String source(String relative) throws Exception {
        Path path = Path.of("src/main/java/com/marcosmoreira/domainmodelstudio").resolve(relative);
        return Files.readString(path, StandardCharsets.UTF_8);
    }
}
