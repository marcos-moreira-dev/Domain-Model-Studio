package com.marcosmoreira.domainmodelstudio.application.sourcecode.corpus;

/** Resultado individual auditable de una expectativa del corpus. */
public record SourceCodeCorpusExpectationResult(SourceCodeCorpusExpectation expectation, boolean passed, String detail) {
    public SourceCodeCorpusExpectationResult {
        if (expectation == null) throw new IllegalArgumentException("expectation no puede ser nulo.");
        detail = detail == null ? "" : detail.strip();
    }
}
