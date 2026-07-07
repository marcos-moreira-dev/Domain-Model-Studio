package com.marcosmoreira.domainmodelstudio.presentation.exportable;

import java.io.BufferedOutputStream;
import java.io.DataOutputStream;
import java.io.IOException;
import java.io.OutputStream;
import java.nio.file.AtomicMoveNotSupportedException;
import java.nio.file.Files;
import java.nio.file.Path;
import java.nio.file.StandardCopyOption;
import java.util.Objects;
import java.util.zip.CRC32;
import java.util.zip.Deflater;
import java.util.zip.DeflaterOutputStream;

/**
 * Escritor PNG RGB progresivo y lossless.
 *
 * <p>Consume una fila ARGB por vez, aplica un filtro PNG adaptativo y emite IDAT
 * comprimidos en bloques. De esta forma el archivo final puede ser enorme sin
 * mantener el bitmap completo ni el flujo comprimido completo en memoria.</p>
 */
public final class StreamingPngWriter {

    private static final byte[] PNG_SIGNATURE = {
            (byte) 0x89, 0x50, 0x4E, 0x47, 0x0D, 0x0A, 0x1A, 0x0A
    };
    private static final byte[] IHDR = {'I', 'H', 'D', 'R'};
    private static final byte[] IDAT = {'I', 'D', 'A', 'T'};
    private static final byte[] IEND = {'I', 'E', 'N', 'D'};
    private static final int CHANNELS = 3;
    private static final int IDAT_CHUNK_SIZE = 64 * 1024;

    @FunctionalInterface
    public interface ArgbRowSource {
        void readRow(int y, int[] destination) throws IOException;
    }

    public void write(int width, int height, Path targetFile, ArgbRowSource source) throws IOException {
        if (width <= 0 || height <= 0) {
            throw new IOException("Las dimensiones PNG deben ser positivas.");
        }
        Objects.requireNonNull(source, "source");
        Path target = normalizeTarget(targetFile);
        Path temporary = Files.createTempFile(target.getParent(), ".dms-streaming-", ".png");
        boolean completed = false;
        try {
            encode(width, height, temporary, source);
            replaceTarget(temporary, target);
            completed = true;
        } finally {
            if (!completed) {
                Files.deleteIfExists(temporary);
            }
        }
    }

    private static void encode(int width, int height, Path target, ArgbRowSource source) throws IOException {
        try (DataOutputStream output = new DataOutputStream(new BufferedOutputStream(Files.newOutputStream(target)))) {
            output.write(PNG_SIGNATURE);
            writeHeader(output, width, height);
            IdatChunkOutputStream idat = new IdatChunkOutputStream(output, IDAT_CHUNK_SIZE);
            Deflater deflater = new Deflater(Deflater.BEST_COMPRESSION);
            try {
                DeflaterOutputStream compressed = new DeflaterOutputStream(idat, deflater, IDAT_CHUNK_SIZE, true);
                writeRows(width, height, source, compressed);
                compressed.finish();
                compressed.flush();
                idat.finish();
            } finally {
                deflater.end();
            }
            writeChunk(output, IEND, new byte[0], 0, 0);
        }
    }

    private static void writeRows(
            int width,
            int height,
            ArgbRowSource source,
            OutputStream compressed
    ) throws IOException {
        int[] argb = new int[width];
        byte[] raw = new byte[Math.multiplyExact(width, CHANNELS)];
        byte[] previous = new byte[raw.length];
        byte[][] candidates = new byte[5][raw.length];
        for (int y = 0; y < height; y++) {
            source.readRow(y, argb);
            toRgb(argb, raw);
            int filter = selectFilter(raw, previous, candidates);
            compressed.write(filter);
            compressed.write(candidates[filter]);
            byte[] swap = previous;
            previous = raw;
            raw = swap;
        }
    }

    private static void toRgb(int[] argb, byte[] rgb) {
        int offset = 0;
        for (int value : argb) {
            rgb[offset++] = (byte) (value >>> 16);
            rgb[offset++] = (byte) (value >>> 8);
            rgb[offset++] = (byte) value;
        }
    }

    private static int selectFilter(byte[] raw, byte[] previous, byte[][] candidates) {
        long bestScore = Long.MAX_VALUE;
        int best = 0;
        for (int filter = 0; filter <= 4; filter++) {
            byte[] output = candidates[filter];
            long score = applyFilter(filter, raw, previous, output);
            if (score < bestScore) {
                bestScore = score;
                best = filter;
            }
        }
        return best;
    }

    private static long applyFilter(int filter, byte[] raw, byte[] previous, byte[] output) {
        long score = 0L;
        for (int index = 0; index < raw.length; index++) {
            int value = raw[index] & 0xFF;
            int left = index >= CHANNELS ? raw[index - CHANNELS] & 0xFF : 0;
            int up = previous[index] & 0xFF;
            int upLeft = index >= CHANNELS ? previous[index - CHANNELS] & 0xFF : 0;
            int predictor = switch (filter) {
                case 0 -> 0;
                case 1 -> left;
                case 2 -> up;
                case 3 -> (left + up) >>> 1;
                case 4 -> paeth(left, up, upLeft);
                default -> throw new IllegalArgumentException("Filtro PNG no soportado: " + filter);
            };
            int filtered = (value - predictor) & 0xFF;
            output[index] = (byte) filtered;
            score += Math.abs((byte) filtered);
        }
        return score;
    }

    private static int paeth(int left, int up, int upLeft) {
        int prediction = left + up - upLeft;
        int leftDistance = Math.abs(prediction - left);
        int upDistance = Math.abs(prediction - up);
        int diagonalDistance = Math.abs(prediction - upLeft);
        if (leftDistance <= upDistance && leftDistance <= diagonalDistance) {
            return left;
        }
        return upDistance <= diagonalDistance ? up : upLeft;
    }

    private static void writeHeader(DataOutputStream output, int width, int height) throws IOException {
        byte[] header = new byte[13];
        writeInt(header, 0, width);
        writeInt(header, 4, height);
        header[8] = 8;
        header[9] = 2;
        header[10] = 0;
        header[11] = 0;
        header[12] = 0;
        writeChunk(output, IHDR, header, 0, header.length);
    }

    private static void writeInt(byte[] target, int offset, int value) {
        target[offset] = (byte) (value >>> 24);
        target[offset + 1] = (byte) (value >>> 16);
        target[offset + 2] = (byte) (value >>> 8);
        target[offset + 3] = (byte) value;
    }

    private static void writeChunk(
            DataOutputStream output,
            byte[] type,
            byte[] data,
            int offset,
            int length
    ) throws IOException {
        output.writeInt(length);
        output.write(type);
        output.write(data, offset, length);
        CRC32 crc = new CRC32();
        crc.update(type);
        crc.update(data, offset, length);
        output.writeInt((int) crc.getValue());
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

    private static void replaceTarget(Path source, Path target) throws IOException {
        try {
            Files.move(source, target, StandardCopyOption.REPLACE_EXISTING, StandardCopyOption.ATOMIC_MOVE);
        } catch (AtomicMoveNotSupportedException exception) {
            Files.move(source, target, StandardCopyOption.REPLACE_EXISTING);
        }
    }

    private static final class IdatChunkOutputStream extends OutputStream {
        private final DataOutputStream output;
        private final byte[] buffer;
        private int size;

        private IdatChunkOutputStream(DataOutputStream output, int chunkSize) {
            this.output = output;
            this.buffer = new byte[chunkSize];
        }

        @Override
        public void write(int value) throws IOException {
            if (size == buffer.length) {
                flushChunk();
            }
            buffer[size++] = (byte) value;
        }

        @Override
        public void write(byte[] data, int offset, int length) throws IOException {
            int remaining = length;
            int cursor = offset;
            while (remaining > 0) {
                if (size == buffer.length) {
                    flushChunk();
                }
                int copy = Math.min(remaining, buffer.length - size);
                System.arraycopy(data, cursor, buffer, size, copy);
                size += copy;
                cursor += copy;
                remaining -= copy;
            }
        }

        private void finish() throws IOException {
            flushChunk();
        }

        private void flushChunk() throws IOException {
            if (size == 0) {
                return;
            }
            writeChunk(output, IDAT, buffer, 0, size);
            size = 0;
        }
    }
}
