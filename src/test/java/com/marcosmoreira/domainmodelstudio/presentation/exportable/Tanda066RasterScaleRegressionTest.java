package com.marcosmoreira.domainmodelstudio.presentation.exportable;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertNotNull;
import static org.junit.jupiter.api.Assertions.assertTrue;

import com.marcosmoreira.domainmodelstudio.application.export.RasterExportMode;
import com.marcosmoreira.domainmodelstudio.application.export.RasterExportPlan;
import com.marcosmoreira.domainmodelstudio.application.export.RasterExportPlanningPolicy;
import java.awt.image.BufferedImage;
import java.nio.file.Files;
import java.nio.file.Path;
import javax.imageio.ImageIO;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.io.TempDir;

class Tanda066RasterScaleRegressionTest {

    @TempDir
    Path tempDir;

    @Test
    void referenceHugeCanvasUsesBoundedStreamingInsteadOfWholeBitmap() throws Exception {
        RasterExportPlan plan = new RasterExportPlanningPolicy().plan(6314.0, 48898.0, 2.0);

        assertEquals(RasterExportMode.TILED_STREAMING, plan.mode());
        assertTrue(plan.scaleAdjusted());
        assertTrue(plan.effectiveScale() > 1.0 && plan.effectiveScale() < 2.0);
        assertTrue(plan.tileCount() > 1);
        assertTrue(plan.peakTileRawBytes() <= RasterExportPlanningPolicy.DEFAULT_TILE_RAW_BYTES);
        assertTrue(plan.rawBytes() > 1_000_000_000L,
                "El caso debe seguir representando un raster bruto gigante para proteger la regresión.");
    }

    @Test
    void simpleLargeDiagramCompressesStronglyAndRemainsPixelExact() throws Exception {
        int width = 3000;
        int height = 1800;
        Path target = tempDir.resolve("large-simple-diagram.png");
        new StreamingPngWriter().write(width, height, target, (y, row) -> {
            for (int x = 0; x < row.length; x++) {
                row[x] = expectedArgb(x, y);
            }
        });

        long rawRgbBytes = (long) width * height * 3L;
        long compressedBytes = Files.size(target);
        assertTrue(compressedBytes < rawRgbBytes / 80L,
                () -> "Compresión insuficiente para diagrama simple: " + compressedBytes);

        BufferedImage decoded = ImageIO.read(target.toFile());
        assertNotNull(decoded);
        assertEquals(width, decoded.getWidth());
        assertEquals(height, decoded.getHeight());
        for (int y : new int[]{0, 199, 899, 1799}) {
            for (int x : new int[]{0, 199, 1499, 2999}) {
                assertEquals(expectedArgb(x, y) & 0x00FFFFFF,
                        decoded.getRGB(x, y) & 0x00FFFFFF);
            }
        }
    }

    private static int expectedArgb(int x, int y) {
        if (x % 300 < 3 || y % 180 < 3) {
            return 0xFF1F2933;
        }
        int cell = (x / 300 + y / 180) % 4;
        return switch (cell) {
            case 0 -> 0xFFFFFFFF;
            case 1 -> 0xFFF4F7FB;
            case 2 -> 0xFFE8EEF6;
            default -> 0xFFDDE6F0;
        };
    }
}
