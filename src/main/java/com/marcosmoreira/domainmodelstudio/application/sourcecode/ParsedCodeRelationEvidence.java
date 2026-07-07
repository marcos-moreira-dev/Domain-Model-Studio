package com.marcosmoreira.domainmodelstudio.application.sourcecode;

import java.util.LinkedHashMap;
import java.util.Map;

/** Evidencia auditable que explica por qué existe una relación inferida o explícita. */
public record ParsedCodeRelationEvidence(
        String reason,
        String sourceMemberId,
        String sourceExpression,
        ParsedCodeSourceSpan sourceSpan,
        ParsedCodeConfidence confidence,
        Map<String, String> metadata
) {
    public ParsedCodeRelationEvidence {
        reason = normalize(reason);
        sourceMemberId = normalize(sourceMemberId);
        sourceExpression = normalize(sourceExpression);
        sourceSpan = sourceSpan == null ? ParsedCodeSourceSpan.none() : sourceSpan;
        confidence = confidence == null ? ParsedCodeConfidence.UNKNOWN : confidence;
        metadata = Map.copyOf(metadata == null ? Map.of() : new LinkedHashMap<>(metadata));
    }

    public static ParsedCodeRelationEvidence of(String reason, ParsedCodeConfidence confidence) {
        return new ParsedCodeRelationEvidence(reason, "", "", ParsedCodeSourceSpan.none(), confidence, Map.of());
    }

    private static String normalize(String value) {
        return value == null ? "" : value.strip();
    }
}
