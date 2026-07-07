package com.marcosmoreira.domainmodelstudio.presentation.exportable;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertNotNull;
import static org.junit.jupiter.api.Assertions.assertTrue;

import java.awt.image.BufferedImage;
import java.nio.file.Files;
import java.nio.file.Path;
import javax.imageio.ImageIO;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.io.TempDir;

class StreamingPngWriterTest {

    @TempDir
    Path tempDir;

    @Test
    void shouldWriteLosslessProgressivePngWithoutWholeBitmapInput() throws Exception {
        int width = 1200;
        int height = 800;
        Path target = tempDir.resolve("diagram.png");
        StreamingPngWriter writer = new StreamingPngWriter();

        writer.write(width, height, target, (y, row) -> {
            for (int x = 0; x < row.length; x++) {
                row[x] = expectedArgb(x, y);
            }
        });

        BufferedImage decoded = ImageIO.read(target.toFile());
        assertNotNull(decoded);
        assertEquals(width, decoded.getWidth());
        assertEquals(height, decoded.getHeight());
        for (int y : new int[]{0, 79, 399, 799}) {
            for (int x : new int[]{0, 99, 599, 1199}) {
                assertEquals(expectedArgb(x, y) & 0x00FFFFFF, decoded.getRGB(x, y) & 0x00FFFFFF);
            }
        }
        long rawRgbBytes = (long) width * height * 3L;
        long compressedBytes = Files.size(target);
        assertTrue(compressedBytes < rawRgbBytes / 20L,
                () -> "El diagrama simple debería comprimirse fuertemente: " + compressedBytes);
    }

    private static int expectedArgb(int x, int y) {
        if (x % 300 < 4 || y % 160 < 4) {
            return 0xFF1F2933;
        }
        if ((x / 300 + y / 160) % 3 == 0) {
            return 0xFFF4F7FB;
        }
        if ((x / 300 + y / 160) % 3 == 1) {
            return 0xFFFFFFFF;
        }
        return 0xFFE8EEF6;
    }
}
