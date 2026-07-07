package com.marcosmoreira.domainmodelstudio.application.sourcecode;

import java.util.Locale;

/** Nivel de confianza con el que un motor de importación produjo una pieza del modelo neutral. */
public enum ParsedCodeConfidence {
    HIGH(90),
    MEDIUM(60),
    LOW(30),
    UNKNOWN(0);

    private final int score;

    ParsedCodeConfidence(int score) {
        this.score = score;
    }

    public int score() {
        return score;
    }

    public static ParsedCodeConfidence fromScore(int score) {
        if (score >= HIGH.score) {
            return HIGH;
        }
        if (score >= MEDIUM.score) {
            return MEDIUM;
        }
        if (score > 0) {
            return LOW;
        }
        return UNKNOWN;
    }

    public static ParsedCodeConfidence fromText(String value) {
        String normalized = value == null ? "" : value.strip().toUpperCase(Locale.ROOT);
        if (normalized.isBlank()) {
            return UNKNOWN;
        }
        for (ParsedCodeConfidence confidence : values()) {
            if (confidence.name().equals(normalized)) {
                return confidence;
            }
        }
        try {
            return fromScore(Integer.parseInt(normalized));
        } catch (NumberFormatException ignored) {
            return UNKNOWN;
        }
    }
}
