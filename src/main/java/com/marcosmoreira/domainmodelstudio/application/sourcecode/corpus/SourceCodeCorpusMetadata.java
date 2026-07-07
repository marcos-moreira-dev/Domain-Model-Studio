package com.marcosmoreira.domainmodelstudio.application.sourcecode.corpus;

import java.time.LocalDate;

/** Identidad reproducible de la matriz de corpus. */
public record SourceCodeCorpusMetadata(String id, String revision, LocalDate verifiedOn, String description) {
    public SourceCodeCorpusMetadata {
        id = required(id, "id");
        revision = required(revision, "revision");
        verifiedOn = verifiedOn == null ? LocalDate.MIN : verifiedOn;
        description = description == null ? "" : description.strip();
    }
    private static String required(String value, String label) {
        String normalized = value == null ? "" : value.strip();
        if (normalized.isBlank()) throw new IllegalArgumentException(label + " no puede estar vacío.");
        return normalized;
    }
}
