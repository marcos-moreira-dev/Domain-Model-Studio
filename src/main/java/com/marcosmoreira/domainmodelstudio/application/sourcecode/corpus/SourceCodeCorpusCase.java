package com.marcosmoreira.domainmodelstudio.application.sourcecode.corpus;

import com.marcosmoreira.domainmodelstudio.application.sourcecode.SourceLanguage;
import java.util.List;

/** Caso autocontenido del corpus, independiente de la ubicación física del checkout. */
public record SourceCodeCorpusCase(
        String id,
        SourceCodeCorpusAxis axis,
        String fixturePath,
        SourceLanguage primaryLanguage,
        String languageVersion,
        String frameworkId,
        String frameworkVersion,
        List<String> tags,
        List<SourceCodeCorpusExpectation> expectations
) {
    public SourceCodeCorpusCase {
        id = required(id, "id");
        axis = axis == null ? SourceCodeCorpusAxis.LANGUAGE_VERSION : axis;
        fixturePath = required(fixturePath, "fixturePath");
        primaryLanguage = primaryLanguage == null ? SourceLanguage.UNKNOWN : primaryLanguage;
        languageVersion = normalize(languageVersion);
        frameworkId = normalize(frameworkId);
        frameworkVersion = normalize(frameworkVersion);
        tags = List.copyOf(tags == null ? List.of() : tags.stream().map(SourceCodeCorpusCase::normalize)
                .filter(value -> !value.isBlank()).distinct().toList());
        expectations = List.copyOf(expectations == null ? List.of() : expectations);
        if (expectations.isEmpty()) throw new IllegalArgumentException("El caso " + id + " debe declarar expectativas.");
    }

    private static String required(String value, String label) {
        String normalized = normalize(value);
        if (normalized.isBlank()) throw new IllegalArgumentException(label + " no puede estar vacío.");
        return normalized;
    }

    private static String normalize(String value) { return value == null ? "" : value.strip(); }
}
