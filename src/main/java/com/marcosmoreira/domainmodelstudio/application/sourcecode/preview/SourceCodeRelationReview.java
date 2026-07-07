package com.marcosmoreira.domainmodelstudio.application.sourcecode.preview;

import com.marcosmoreira.domainmodelstudio.application.sourcecode.ParsedCodeConfidence;
import com.marcosmoreira.domainmodelstudio.application.sourcecode.ParsedCodeRelationKind;
import com.marcosmoreira.domainmodelstudio.application.sourcecode.semantic.SourceCodeRelationDisplayPolicy;
import com.marcosmoreira.domainmodelstudio.application.sourcecode.semantic.SourceCodeSemanticAssertionStatus;
import com.marcosmoreira.domainmodelstudio.application.sourcecode.semantic.SourceCodeSemanticEvidenceKind;

/** Relación neutral preparada para revisión humana antes del mapper UML. */
public record SourceCodeRelationReview(
        String relationId,
        String sourceTypeId,
        String sourceTypeName,
        String targetTypeName,
        ParsedCodeRelationKind kind,
        SourceCodeSemanticAssertionStatus status,
        ParsedCodeConfidence confidence,
        SourceCodeSemanticEvidenceKind evidenceKind,
        SourceCodeRelationDisplayPolicy displayPolicy,
        int evidenceScore,
        boolean resolved,
        String evidence,
        String sourceLocation,
        String semanticPluginId
) {
    public SourceCodeRelationReview {
        relationId = required(relationId, "relationId");
        sourceTypeId = required(sourceTypeId, "sourceTypeId");
        sourceTypeName = normalizeOr(sourceTypeName, sourceTypeId);
        targetTypeName = required(targetTypeName, "targetTypeName");
        kind = kind == null ? ParsedCodeRelationKind.UNKNOWN : kind;
        status = status == null ? SourceCodeSemanticAssertionStatus.UNRESOLVED : status;
        confidence = confidence == null ? ParsedCodeConfidence.UNKNOWN : confidence;
        evidenceKind = evidenceKind == null ? SourceCodeSemanticEvidenceKind.UNKNOWN : evidenceKind;
        displayPolicy = displayPolicy == null ? SourceCodeRelationDisplayPolicy.REVIEW_ONLY : displayPolicy;
        evidenceScore = Math.max(0, Math.min(100, evidenceScore));
        evidence = normalize(evidence);
        sourceLocation = normalize(sourceLocation);
        semanticPluginId = normalize(semanticPluginId);
    }

    public boolean requiresReview() {
        return status == SourceCodeSemanticAssertionStatus.CANDIDATE
                || status == SourceCodeSemanticAssertionStatus.UNRESOLVED
                || displayPolicy == SourceCodeRelationDisplayPolicy.REVIEW_ONLY;
    }

    public boolean visibleByDefault() {
        return displayPolicy == SourceCodeRelationDisplayPolicy.DEFAULT;
    }

    private static String required(String value, String label) {
        String normalized = normalize(value);
        if (normalized.isBlank()) {
            throw new IllegalArgumentException("El " + label + " de la relación revisable no puede estar vacío.");
        }
        return normalized;
    }

    private static String normalizeOr(String value, String fallback) {
        String normalized = normalize(value);
        return normalized.isBlank() ? fallback : normalized;
    }

    private static String normalize(String value) {
        return value == null ? "" : value.strip();
    }
}
