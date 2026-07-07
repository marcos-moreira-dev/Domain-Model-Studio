package com.marcosmoreira.domainmodelstudio.presentation.exportable;

import java.awt.image.BufferedImage;
import java.awt.image.IndexColorModel;
import java.awt.image.WritableRaster;
import java.io.IOException;
import java.nio.file.AtomicMoveNotSupportedException;
import java.nio.file.Files;
import java.nio.file.Path;
import java.nio.file.StandardCopyOption;
import java.util.ArrayList;
import java.util.Iterator;
import java.util.LinkedHashMap;
import java.util.List;
import java.util.Map;
import java.util.Objects;
import javax.imageio.IIOImage;
import javax.imageio.ImageIO;
import javax.imageio.ImageWriteParam;
import javax.imageio.ImageWriter;
import javax.imageio.stream.ImageOutputStream;

/**
 * Escritura PNG transversal con optimización lossless adaptativa.
 *
 * <p>El escritor elimina canales alpha innecesarios, usa paleta indexada exacta
 * cuando la imagen contiene como máximo 256 colores y solicita la máxima
 * compresión DEFLATE disponible al codec PNG del JDK. Genera candidatos
 * temporales y conserva el menor, evitando que cada exportador implemente su
 * propia política.</p>
 */
public final class OptimizedPngWriter {

    private static final int MAX_EXACT_PALETTE_COLORS = 256;

    public void write(BufferedImage source, Path targetFile) throws IOException {
        Objects.requireNonNull(source, "source");
        Path normalized = normalizeTarget(targetFile);
        List<BufferedImage> candidates = candidatesFor(source);
        List<Path> temporaryFiles = new ArrayList<>();
        try {
            Path best = null;
            long bestSize = Long.MAX_VALUE;
            for (int index = 0; index < candidates.size(); index++) {
                Path candidateFile = temporaryFile(normalized, index);
                temporaryFiles.add(candidateFile);
                encodeMaximumCompression(candidates.get(index), candidateFile);
                long size = Files.size(candidateFile);
                if (size < bestSize) {
                    best = candidateFile;
                    bestSize = size;
                }
            }
            if (best == null) {
                throw new IOException("No se pudo producir un PNG optimizado.");
            }
            replaceTarget(best, normalized);
            temporaryFiles.remove(best);
        } finally {
            for (Path temporary : temporaryFiles) {
                Files.deleteIfExists(temporary);
            }
        }
    }

    private static List<BufferedImage> candidatesFor(BufferedImage source) {
        BufferedImage canonical = canonicalTrueColor(source);
        List<BufferedImage> candidates = new ArrayList<>();
        candidates.add(canonical);
        BufferedImage indexed = exactIndexedCandidate(canonical);
        if (indexed != null) {
            candidates.add(indexed);
        }
        return List.copyOf(candidates);
    }

    private static BufferedImage canonicalTrueColor(BufferedImage source) {
        boolean hasTransparency = hasTransparency(source);
        int type = hasTransparency ? BufferedImage.TYPE_INT_ARGB : BufferedImage.TYPE_INT_RGB;
        if (source.getType() == type) {
            return source;
        }
        BufferedImage canonical = new BufferedImage(source.getWidth(), source.getHeight(), type);
        int width = source.getWidth();
        int[] row = new int[width];
        for (int y = 0; y < source.getHeight(); y++) {
            source.getRGB(0, y, width, 1, row, 0, width);
            canonical.setRGB(0, y, width, 1, row, 0, width);
        }
        return canonical;
    }

    private static boolean hasTransparency(BufferedImage image) {
        if (!image.getColorModel().hasAlpha()) {
            return false;
        }
        int width = image.getWidth();
        int[] row = new int[width];
        for (int y = 0; y < image.getHeight(); y++) {
            image.getRGB(0, y, width, 1, row, 0, width);
            for (int argb : row) {
                if ((argb >>> 24) != 0xFF) {
                    return true;
                }
            }
        }
        return false;
    }

    private static BufferedImage exactIndexedCandidate(BufferedImage image) {
        Map<Integer, Integer> paletteIndexes = exactPalette(image);
        if (paletteIndexes == null) {
            return null;
        }
        int paletteSize = paletteIndexes.size();
        int bits = paletteBits(paletteSize);
        byte[] reds = new byte[paletteSize];
        byte[] greens = new byte[paletteSize];
        byte[] blues = new byte[paletteSize];
        byte[] alphas = new byte[paletteSize];
        for (Map.Entry<Integer, Integer> entry : paletteIndexes.entrySet()) {
            int argb = entry.getKey();
            int index = entry.getValue();
            alphas[index] = (byte) (argb >>> 24);
            reds[index] = (byte) (argb >>> 16);
            greens[index] = (byte) (argb >>> 8);
            blues[index] = (byte) argb;
        }
        IndexColorModel colorModel = new IndexColorModel(bits, paletteSize, reds, greens, blues, alphas);
        WritableRaster raster = colorModel.createCompatibleWritableRaster(image.getWidth(), image.getHeight());
        BufferedImage indexed = new BufferedImage(colorModel, raster, false, null);
        int width = image.getWidth();
        int[] row = new int[width];
        for (int y = 0; y < image.getHeight(); y++) {
            image.getRGB(0, y, width, 1, row, 0, width);
            for (int x = 0; x < width; x++) {
                raster.setSample(x, y, 0, paletteIndexes.get(row[x]));
            }
        }
        return indexed;
    }

    private static Map<Integer, Integer> exactPalette(BufferedImage image) {
        Map<Integer, Integer> palette = new LinkedHashMap<>();
        int width = image.getWidth();
        int[] row = new int[width];
        for (int y = 0; y < image.getHeight(); y++) {
            image.getRGB(0, y, width, 1, row, 0, width);
            for (int argb : row) {
                if (!palette.containsKey(argb)) {
                    if (palette.size() >= MAX_EXACT_PALETTE_COLORS) {
                        return null;
                    }
                    palette.put(argb, palette.size());
                }
            }
        }
        return palette;
    }

    private static int paletteBits(int colors) {
        if (colors <= 2) {
            return 1;
        }
        if (colors <= 4) {
            return 2;
        }
        if (colors <= 16) {
            return 4;
        }
        return 8;
    }

    private static void encodeMaximumCompression(BufferedImage image, Path target) throws IOException {
        Iterator<ImageWriter> writers = ImageIO.getImageWritersByFormatName("png");
        if (!writers.hasNext()) {
            throw new IOException("No existe un codec PNG disponible en ImageIO.");
        }
        ImageWriter writer = writers.next();
        try (ImageOutputStream output = ImageIO.createImageOutputStream(target.toFile())) {
            writer.setOutput(output);
            ImageWriteParam parameters = writer.getDefaultWriteParam();
            configureMaximumCompression(parameters);
            writer.write(null, new IIOImage(image, null, null), parameters);
        } finally {
            writer.dispose();
        }
    }

    private static void configureMaximumCompression(ImageWriteParam parameters) {
        if (!parameters.canWriteCompressed()) {
            return;
        }
        parameters.setCompressionMode(ImageWriteParam.MODE_EXPLICIT);
        String[] types = parameters.getCompressionTypes();
        if (types != null && types.length > 0) {
            parameters.setCompressionType(types[0]);
        }
        parameters.setCompressionQuality(0.0f);
    }

    private static Path normalizeTarget(Path targetFile) throws IOException {
        if (targetFile == null) {
            throw new IOException("No se indicó archivo destino para PNG.");
        }
        Path normalized = targetFile.toAbsolutePath().normalize();
        Path parent = normalized.getParent();
        if (parent != null) {
            Files.createDirectories(parent);
        }
        return normalized;
    }

    private static Path temporaryFile(Path target, int index) throws IOException {
        Path parent = target.getParent();
        String name = target.getFileName() == null ? "export.png" : target.getFileName().toString();
        return Files.createTempFile(parent, "." + name + ".candidate-" + index + "-", ".png");
    }

    private static void replaceTarget(Path source, Path target) throws IOException {
        try {
            Files.move(source, target, StandardCopyOption.REPLACE_EXISTING, StandardCopyOption.ATOMIC_MOVE);
        } catch (AtomicMoveNotSupportedException exception) {
            Files.move(source, target, StandardCopyOption.REPLACE_EXISTING);
        }
    }
}
