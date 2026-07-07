package com.marcosmoreira.domainmodelstudio.application.sourcecode.semantic;

import com.marcosmoreira.domainmodelstudio.application.sourcecode.ParsedCodeConfidence;

/** Confianza transversal, con conversión hacia el modelo neutral existente. */
public enum SourceCodeSemanticConfidence {
    HIGH(ParsedCodeConfidence.HIGH),
    MEDIUM(ParsedCodeConfidence.MEDIUM),
    LOW(ParsedCodeConfidence.LOW),
    UNKNOWN(ParsedCodeConfidence.UNKNOWN);

    private final ParsedCodeConfidence parsedCodeConfidence;

    SourceCodeSemanticConfidence(ParsedCodeConfidence parsedCodeConfidence) {
        this.parsedCodeConfidence = parsedCodeConfidence;
    }

    public ParsedCodeConfidence parsedCodeConfidence() {
        return parsedCodeConfidence;
    }

    public boolean isAtLeast(SourceCodeSemanticConfidence other) {
        return parsedCodeConfidence.score() >= other.parsedCodeConfidence.score();
    }
}
