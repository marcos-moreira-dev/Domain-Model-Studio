package com.marcosmoreira.domainmodelstudio.regression;

import java.nio.file.Path;

/** Caso histórico nominal con una prueba testigo que protege su cierre. */
record HistoricalRegressionCase(
        String id,
        String title,
        int closedInTanda,
        Path witnessSource
) {
    HistoricalRegressionCase {
        id = required(id, "id");
        title = required(title, "title");
        if (closedInTanda < 1) {
            throw new IllegalArgumentException("closedInTanda debe ser positivo");
        }
        if (witnessSource == null) {
            throw new IllegalArgumentException("witnessSource no puede ser nulo");
        }
    }

    private static String required(String value, String label) {
        String normalized = value == null ? "" : value.strip();
        if (normalized.isBlank()) {
            throw new IllegalArgumentException(label + " no puede estar vacío");
        }
        return normalized;
    }
}
