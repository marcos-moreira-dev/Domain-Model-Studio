package com.marcosmoreira.domainmodelstudio.presentation.exportable;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertTrue;

import java.awt.image.BufferedImage;
import java.awt.image.IndexColorModel;
import java.nio.file.Files;
import java.nio.file.Path;
import javax.imageio.ImageIO;
import org.junit.jupiter.api.Test;

class OptimizedPngWriterTest {

    private final OptimizedPngWriter writer = new OptimizedPngWriter();

    @Test
    void simpleDiagramShouldUseExactPaletteAndCompressFarBelowRawRaster() throws Exception {
        BufferedImage source = new BufferedImage(1200, 800, BufferedImage.TYPE_INT_ARGB);
        for (int y = 0; y < source.getHeight(); y++) {
            for (int x = 0; x < source.getWidth(); x++) {
                source.setRGB(x, y, colorFor(x, y));
            }
        }
        Path target = Files.createTempDirectory("dms-png-opt").resolve("diagram.png");

        writer.write(source, target);

        BufferedImage restored = ImageIO.read(target.toFile());
        assertTrue(restored.getColorModel() instanceof IndexColorModel,
                "Un diagrama de pocos colores debe aprovechar paleta indexada exacta.");
        assertSamePixels(source, restored);
        long rawBytes = (long) source.getWidth() * source.getHeight() * 4L;
        assertTrue(Files.size(target) < rawBytes / 100L,
                "La imagen estructurada debería comprimirse al menos 100x frente al raster ARGB bruto.");
    }

    @Test
    void transparencyMustRoundTripWithoutLoss() throws Exception {
        BufferedImage source = new BufferedImage(64, 64, BufferedImage.TYPE_INT_ARGB);
        for (int y = 0; y < source.getHeight(); y++) {
            for (int x = 0; x < source.getWidth(); x++) {
                int alpha = (x + y) % 3 == 0 ? 0x40 : 0xFF;
                source.setRGB(x, y, (alpha << 24) | 0x00336699);
            }
        }
        Path target = Files.createTempDirectory("dms-png-alpha").resolve("alpha.png");

        writer.write(source, target);

        assertSamePixels(source, ImageIO.read(target.toFile()));
    }

    private static int colorFor(int x, int y) {
        if (x < 600 && y < 400) {
            return 0xFFFFFFFF;
        }
        if (x >= 600 && y < 400) {
            return 0xFF202020;
        }
        if (x < 600) {
            return 0xFFE0E0E0;
        }
        return 0xFFB03030;
    }

    private static void assertSamePixels(BufferedImage expected, BufferedImage actual) {
        assertEquals(expected.getWidth(), actual.getWidth());
        assertEquals(expected.getHeight(), actual.getHeight());
        for (int y = 0; y < expected.getHeight(); y++) {
            for (int x = 0; x < expected.getWidth(); x++) {
                assertEquals(expected.getRGB(x, y), actual.getRGB(x, y),
                        "Pixel distinto en " + x + "," + y);
            }
        }
    }
}
