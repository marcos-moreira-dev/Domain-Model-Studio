package com.marcosmoreira.domainmodelstudio.application.sourcecode.semantic;

import com.marcosmoreira.domainmodelstudio.application.sourcecode.ParsedCodeSourceSpan;

import java.util.LinkedHashMap;
import java.util.Map;

/** Evidencia normalizada que explica una decisión del motor código a UML. */
public record SourceCodeSemanticEvidence(
        SourceCodeSemanticEvidenceKind kind,
        String description,
        String symbol,
        ParsedCodeSourceSpan sourceSpan,
        SourceCodeSemanticConfidence confidence,
        Map<String, String> metadata
) {
    public SourceCodeSemanticEvidence {
        kind = kind == null ? SourceCodeSemanticEvidenceKind.UNKNOWN : kind;
        description = normalize(description);
        symbol = normalize(symbol);
        sourceSpan = sourceSpan == null ? ParsedCodeSourceSpan.none() : sourceSpan;
        confidence = confidence == null ? SourceCodeSemanticConfidence.UNKNOWN : confidence;
        metadata = Map.copyOf(metadata == null ? Map.of() : new LinkedHashMap<>(metadata));
    }

    public static SourceCodeSemanticEvidence of(SourceCodeSemanticEvidenceKind kind,
                                                String description,
                                                SourceCodeSemanticConfidence confidence) {
        return new SourceCodeSemanticEvidence(kind, description, "", ParsedCodeSourceSpan.none(), confidence, Map.of());
    }

    private static String normalize(String value) {
        return value == null ? "" : value.strip();
    }
}
