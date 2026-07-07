package com.marcosmoreira.domainmodelstudio.infrastructure.svg.specialized;

import com.marcosmoreira.domainmodelstudio.application.visual.SequenceTimelineLayoutPolicy;
import java.text.Normalizer;
import java.util.ArrayList;
import java.util.List;
import java.util.Locale;

/**
 * Contrato geométrico del SVG especializado de UML Secuencia.
 *
 * <p>El canvas y el exportador no deben contar historias distintas: ambos usan filas
 * temporales separadas y solo desplazan el contenido en Y para dejar espacio al encabezado
 * documental del SVG. Este helper concentra ese desplazamiento y el ajuste de etiquetas
 * para que el exportador no vuelva a colapsar mensajes largos en una sola línea ilegible.</p>
 */
final class SpecializedSvgSequenceGeometry {

    static final double MESSAGE_LABEL_MIN_WIDTH = 96.0;
    static final double MESSAGE_LABEL_MAX_WIDTH = 340.0;
    static final double MESSAGE_LABEL_HORIZONTAL_PADDING = 20.0;
    static final double MESSAGE_LABEL_VERTICAL_PADDING = 8.0;
    static final double MESSAGE_LABEL_LINE_HEIGHT = 14.0;
    private static final double AVG_CHAR_WIDTH = 6.2;

    private SpecializedSvgSequenceGeometry() {
    }

    static double messageY(int zeroBasedIndex) {
        return SpecializedSvgConstants.SEQUENCE_MESSAGE_START_Y
                + Math.max(0, zeroBasedIndex) * SpecializedSvgConstants.SEQUENCE_MESSAGE_ROW_GAP;
    }

    static double layoutToSvgYOffset() {
        return SpecializedSvgConstants.SEQUENCE_MESSAGE_START_Y
                - SequenceTimelineLayoutPolicy.MESSAGE_START_Y;
    }

    static double contentYFromLayout(double layoutY) {
        return layoutY + layoutToSvgYOffset();
    }

    static double fragmentY(int startMessageIndex) {
        return messageY(Math.max(1, startMessageIndex) - 1) - 34.0;
    }

    static double fragmentHeight(int startMessageIndex, int endMessageIndex, int operandCount) {
        int start = Math.max(1, startMessageIndex);
        int end = Math.max(start, endMessageIndex);
        int rows = Math.max(1, end - start + 1);
        int operands = Math.max(1, operandCount);
        double byMessages = rows * SpecializedSvgConstants.SEQUENCE_MESSAGE_ROW_GAP + 34.0 + 40.0;
        double byOperands = 34.0 + operands * 54.0 + 20.0;
        return Math.max(150.0, Math.max(byMessages, byOperands));
    }

    static boolean returnMessage(String kind, String label) {
        String normalized = normalize(kind + " " + label);
        return normalized.contains("respuesta")
                || normalized.contains("retorno")
                || normalized.contains("return")
                || normalized.contains("response")
                || normalized.contains("devuelve")
                || normalized.contains("devuelto")
                || normalized.contains("resultado");
    }

    static boolean asyncMessage(String kind, String label) {
        String normalized = normalize(kind + " " + label);
        return normalized.contains("async")
                || normalized.contains("asincrono")
                || normalized.contains("asynchronous")
                || normalized.contains("notificacion")
                || normalized.contains("evento");
    }

    static WrappedLabel wrapMessageLabel(String label) {
        String normalized = label == null ? "" : label.strip();
        if (normalized.isBlank()) {
            return new WrappedLabel(List.of(), MESSAGE_LABEL_MIN_WIDTH, 0.0);
        }
        double preferredWidth = Math.min(
                MESSAGE_LABEL_MAX_WIDTH,
                Math.max(MESSAGE_LABEL_MIN_WIDTH, normalized.length() * AVG_CHAR_WIDTH + MESSAGE_LABEL_HORIZONTAL_PADDING));
        int maxCharsPerLine = Math.max(12, (int) Math.floor((preferredWidth - MESSAGE_LABEL_HORIZONTAL_PADDING) / AVG_CHAR_WIDTH));
        List<String> lines = wrapWords(normalized, maxCharsPerLine);
        double height = lines.size() * MESSAGE_LABEL_LINE_HEIGHT + MESSAGE_LABEL_VERTICAL_PADDING;
        return new WrappedLabel(lines, preferredWidth, height);
    }

    private static List<String> wrapWords(String text, int maxCharsPerLine) {
        String[] words = text.split("\\s+");
        List<String> lines = new ArrayList<>();
        StringBuilder current = new StringBuilder();
        for (String word : words) {
            if (word.isBlank()) {
                continue;
            }
            if (current.isEmpty()) {
                appendLongWord(lines, current, word, maxCharsPerLine);
                continue;
            }
            if (current.length() + 1 + word.length() <= maxCharsPerLine) {
                current.append(' ').append(word);
            } else {
                lines.add(current.toString());
                current.setLength(0);
                appendLongWord(lines, current, word, maxCharsPerLine);
            }
        }
        if (!current.isEmpty()) {
            lines.add(current.toString());
        }
        return lines.isEmpty() ? List.of(text) : List.copyOf(lines);
    }

    private static void appendLongWord(List<String> lines, StringBuilder current, String word, int maxCharsPerLine) {
        if (word.length() <= maxCharsPerLine) {
            current.append(word);
            return;
        }
        int start = 0;
        while (start < word.length()) {
            int end = Math.min(word.length(), start + maxCharsPerLine);
            String slice = word.substring(start, end);
            if (end < word.length()) {
                lines.add(slice + "…");
            } else {
                current.append(slice);
            }
            start = end;
        }
    }

    private static String normalize(String value) {
        return Normalizer.normalize(value == null ? "" : value, Normalizer.Form.NFD)
                .replaceAll("\\p{M}", "")
                .toLowerCase(Locale.ROOT)
                .strip();
    }

    record WrappedLabel(List<String> lines, double width, double height) {
        WrappedLabel {
            lines = lines == null ? List.of() : List.copyOf(lines);
            width = Math.max(MESSAGE_LABEL_MIN_WIDTH, Math.min(MESSAGE_LABEL_MAX_WIDTH, width));
            height = Math.max(0.0, height);
        }
    }
}
