package com.marcosmoreira.domainmodelstudio.application.sourcecode.compatibility;

import com.marcosmoreira.domainmodelstudio.application.sourcecode.ParsedCodeConfidence;
import com.marcosmoreira.domainmodelstudio.application.sourcecode.ParsedCodeSourceSpan;

/** Evidencia trazable usada para detectar o justificar una versión. */
public record CompatibilityEvidence(
        CompatibilityEvidenceKind kind,
        String location,
        String key,
        String observedValue,
        ParsedCodeConfidence confidence,
        ParsedCodeSourceSpan sourceSpan
) {
    public CompatibilityEvidence {
        kind = kind == null ? CompatibilityEvidenceKind.OTHER : kind;
        location = normalize(location);
        key = normalize(key);
        observedValue = normalize(observedValue);
        confidence = confidence == null ? ParsedCodeConfidence.UNKNOWN : confidence;
        sourceSpan = sourceSpan == null ? ParsedCodeSourceSpan.none() : sourceSpan;
    }

    public static CompatibilityEvidence file(
            CompatibilityEvidenceKind kind,
            String location,
            String key,
            String observedValue,
            ParsedCodeConfidence confidence
    ) {
        return new CompatibilityEvidence(kind, location, key, observedValue, confidence, ParsedCodeSourceSpan.none());
    }

    private static String normalize(String value) {
        return value == null ? "" : value.strip();
    }
}
