package com.marcosmoreira.domainmodelstudio.application.sourcecode.semantic;

import com.marcosmoreira.domainmodelstudio.application.sourcecode.ParsedCodeConfidence;

import java.util.LinkedHashMap;
import java.util.List;
import java.util.Map;

/** Afirmación estructural auditable antes de pintarla como UML. */
public record SourceCodeSemanticAssertion(
        SourceCodeSemanticAssertionStatus status,
        SourceCodeSemanticConfidence confidence,
        String reason,
        List<SourceCodeSemanticEvidence> evidence,
        Map<String, String> metadata
) {
    public SourceCodeSemanticAssertion {
        status = status == null ? SourceCodeSemanticAssertionStatus.UNRESOLVED : status;
        evidence = List.copyOf(evidence == null ? List.of() : evidence);
        confidence = confidence == null ? confidenceFromEvidence(evidence) : confidence;
        reason = normalize(reason);
        metadata = Map.copyOf(metadata == null ? Map.of() : new LinkedHashMap<>(metadata));
    }

    public boolean confirmed() {
        return status == SourceCodeSemanticAssertionStatus.CONFIRMED;
    }

    public boolean candidate() {
        return status == SourceCodeSemanticAssertionStatus.CANDIDATE;
    }

    public ParsedCodeConfidence parsedCodeConfidence() {
        return confidence.parsedCodeConfidence();
    }

    public static SourceCodeSemanticAssertion confirmed(String reason, SourceCodeSemanticEvidence evidence) {
        return new SourceCodeSemanticAssertion(SourceCodeSemanticAssertionStatus.CONFIRMED, null, reason, List.of(evidence), Map.of());
    }

    public static SourceCodeSemanticAssertion candidate(String reason, SourceCodeSemanticEvidence evidence) {
        return new SourceCodeSemanticAssertion(SourceCodeSemanticAssertionStatus.CANDIDATE, null, reason, List.of(evidence), Map.of());
    }

    public static SourceCodeSemanticAssertion unresolved(String reason) {
        return new SourceCodeSemanticAssertion(SourceCodeSemanticAssertionStatus.UNRESOLVED,
                SourceCodeSemanticConfidence.UNKNOWN, reason, List.of(), Map.of());
    }

    private static SourceCodeSemanticConfidence confidenceFromEvidence(List<SourceCodeSemanticEvidence> evidence) {
        if (evidence == null || evidence.isEmpty()) {
            return SourceCodeSemanticConfidence.UNKNOWN;
        }
        int max = evidence.stream().map(SourceCodeSemanticEvidence::confidence)
                .map(SourceCodeSemanticConfidence::parsedCodeConfidence)
                .mapToInt(ParsedCodeConfidence::score).max().orElse(0);
        if (max >= ParsedCodeConfidence.HIGH.score()) {
            return SourceCodeSemanticConfidence.HIGH;
        }
        if (max >= ParsedCodeConfidence.MEDIUM.score()) {
            return SourceCodeSemanticConfidence.MEDIUM;
        }
        if (max > 0) {
            return SourceCodeSemanticConfidence.LOW;
        }
        return SourceCodeSemanticConfidence.UNKNOWN;
    }

    private static String normalize(String value) {
        return value == null ? "" : value.strip();
    }
}
