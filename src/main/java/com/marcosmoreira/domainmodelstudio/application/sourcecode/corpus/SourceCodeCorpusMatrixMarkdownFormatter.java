package com.marcosmoreira.domainmodelstudio.application.sourcecode.corpus;

import java.util.Comparator;

/** Proyección determinista de la matriz para documentación revisable y diff de CI. */
public final class SourceCodeCorpusMatrixMarkdownFormatter {
    public String format(SourceCodeCompatibilityParityCorpus corpus) {
        if (corpus == null) throw new IllegalArgumentException("corpus no puede ser nulo.");
        StringBuilder out = new StringBuilder();
        out.append("# Matriz de compatibilidad y paridad semántica\n\n")
                .append("- Corpus: `").append(corpus.metadata().id()).append("`\n")
                .append("- Revisión: `").append(corpus.metadata().revision()).append("`\n")
                .append("- Verificado: `").append(corpus.metadata().verifiedOn()).append("`\n\n")
                .append("| Caso | Eje | Lenguaje | Versión | Framework | Versión framework | Expectativas |\n")
                .append("|---|---|---|---|---|---|---:|\n");
        corpus.cases().stream().sorted(Comparator.comparing(SourceCodeCorpusCase::id)).forEach(item -> out
                .append('|').append(cell(item.id()))
                .append('|').append(item.axis())
                .append('|').append(item.primaryLanguage().id())
                .append('|').append(cell(item.languageVersion()))
                .append('|').append(cell(item.frameworkId()))
                .append('|').append(cell(item.frameworkVersion()))
                .append('|').append(item.expectations().size())
                .append("|\n"));
        return out.toString();
    }

    private static String cell(String value) {
        String normalized = value == null ? "" : value.strip();
        return normalized.isBlank() ? "—" : normalized.replace("|", "\\|");
    }
}
