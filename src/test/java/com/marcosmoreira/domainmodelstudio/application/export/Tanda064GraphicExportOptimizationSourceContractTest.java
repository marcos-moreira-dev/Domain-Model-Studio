package com.marcosmoreira.domainmodelstudio.application.export;

import static org.junit.jupiter.api.Assertions.assertFalse;
import static org.junit.jupiter.api.Assertions.assertTrue;

import java.nio.charset.StandardCharsets;
import java.nio.file.Files;
import java.nio.file.Path;
import org.junit.jupiter.api.Test;

class Tanda064GraphicExportOptimizationSourceContractTest {

    @Test
    void allCurrentPngAndSvgPersistenceRoutesShouldUseSharedOptimizers() throws Exception {
        String interactive = source("presentation/interactivecanvas/InteractiveCanvasPngExporter.java");
        String conceptual = source("presentation/canvas/CanvasPngExporter.java");
        String matrix = source("presentation/exportable/MatrixSnapshotExporter.java");
        String svgUseCase = source("application/export/ExportSvgUseCase.java");
        String batch = source("infrastructure/batchexport/FileSystemClientBatchExporter.java");

        assertTrue(interactive.contains("OptimizedPngWriter"));
        assertTrue(conceptual.contains("OptimizedPngWriter"));
        assertTrue(matrix.contains("OptimizedPngWriter"));
        assertFalse(interactive.contains("ImageIO.write"));
        assertFalse(conceptual.contains("ImageIO.write"));
        assertFalse(matrix.contains("ImageIO.write"));
        assertTrue(svgUseCase.contains("SvgExportOptimizer"));
        assertTrue(batch.contains("SvgExportOptimizer"));
    }

    private static String source(String relative) throws Exception {
        Path path = Path.of("src/main/java/com/marcosmoreira/domainmodelstudio").resolve(relative);
        return Files.readString(path, StandardCharsets.UTF_8);
    }
}
