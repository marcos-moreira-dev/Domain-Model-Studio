package com.marcosmoreira.domainmodelstudio.application.sourcecode.preview;

import com.marcosmoreira.domainmodelstudio.application.sourcecode.ParsedCodeConfidence;
import com.marcosmoreira.domainmodelstudio.application.sourcecode.ParsedCodeMetadataKeys;
import com.marcosmoreira.domainmodelstudio.application.sourcecode.ParsedCodeProject;
import com.marcosmoreira.domainmodelstudio.application.sourcecode.ParsedCodeRelation;
import com.marcosmoreira.domainmodelstudio.application.sourcecode.ParsedCodeType;
import com.marcosmoreira.domainmodelstudio.application.sourcecode.semantic.SourceCodeRelationDisplayPolicy;
import com.marcosmoreira.domainmodelstudio.application.sourcecode.semantic.SourceCodeRelationInferencePolicy;
import com.marcosmoreira.domainmodelstudio.application.sourcecode.semantic.SourceCodeSemanticAssertionStatus;
import com.marcosmoreira.domainmodelstudio.application.sourcecode.semantic.SourceCodeSemanticEvidenceKind;

import java.util.Comparator;
import java.util.HashMap;
import java.util.List;
import java.util.Map;

/** Traduce relaciones neutrales a filas auditables sin decidir nuevos conectores UML. */
public final class SourceCodeRelationReviewFactory {

    public List<SourceCodeRelationReview> create(ParsedCodeProject project) {
        if (project == null) {
            return List.of();
        }
        Map<String, String> typeNames = new HashMap<>();
        for (ParsedCodeType type : project.types()) {
            typeNames.put(type.id(), type.simpleName());
        }
        return project.relations().stream()
                .map(relation -> toReview(relation, typeNames.get(relation.sourceTypeId())))
                .sorted(Comparator.comparing(SourceCodeRelationReview::requiresReview).reversed()
                        .thenComparing(SourceCodeRelationReview::evidenceScore)
                        .thenComparing(SourceCodeRelationReview::sourceTypeName)
                        .thenComparing(SourceCodeRelationReview::targetTypeName))
                .toList();
    }

    private SourceCodeRelationReview toReview(ParsedCodeRelation relation, String sourceTypeName) {
        Map<String, String> metadata = relation.metadata();
        SourceCodeSemanticAssertionStatus status = enumValue(
                SourceCodeSemanticAssertionStatus.class,
                metadata.get(ParsedCodeMetadataKeys.SEMANTIC_ASSERTION_STATUS),
                SourceCodeRelationInferencePolicy.visibleByDefault(metadata)
                        ? SourceCodeSemanticAssertionStatus.CONFIRMED
                        : SourceCodeSemanticAssertionStatus.UNRESOLVED);
        SourceCodeRelationDisplayPolicy display = enumValue(
                SourceCodeRelationDisplayPolicy.class,
                metadata.get(ParsedCodeMetadataKeys.RELATION_DISPLAY_POLICY),
                SourceCodeRelationInferencePolicy.visibleByDefault(metadata)
                        ? SourceCodeRelationDisplayPolicy.DEFAULT
                        : SourceCodeRelationDisplayPolicy.REVIEW_ONLY);
        SourceCodeSemanticEvidenceKind evidenceKind = enumValue(
                SourceCodeSemanticEvidenceKind.class,
                metadata.get(ParsedCodeMetadataKeys.SEMANTIC_EVIDENCE_KIND),
                SourceCodeSemanticEvidenceKind.UNKNOWN);
        ParsedCodeConfidence confidence = relation.confidence();
        int score = intValue(metadata.get(ParsedCodeMetadataKeys.RELATION_EVIDENCE_SCORE), confidence.score());
        String evidence = metadata.getOrDefault(ParsedCodeMetadataKeys.RELATION_EVIDENCE,
                metadata.getOrDefault(ParsedCodeMetadataKeys.INFERENCE_REASON,
                        relation.evidence().isEmpty() ? "" : relation.evidence().getFirst().reason()));
        return new SourceCodeRelationReview(
                relation.id(),
                relation.sourceTypeId(),
                sourceTypeName,
                relation.targetTypeName(),
                relation.kind(),
                status,
                confidence,
                evidenceKind,
                display,
                score,
                relation.isResolved(),
                evidence,
                relation.sourceSpan().compactLabel(),
                metadata.getOrDefault(ParsedCodeMetadataKeys.SEMANTIC_PLUGIN_ID, ""));
    }

    private static int intValue(String value, int fallback) {
        try {
            return Integer.parseInt(value == null ? "" : value.strip());
        } catch (NumberFormatException ignored) {
            return fallback;
        }
    }

    private static <E extends Enum<E>> E enumValue(Class<E> type, String value, E fallback) {
        String normalized = value == null ? "" : value.strip();
        if (normalized.isBlank()) {
            return fallback;
        }
        try {
            return Enum.valueOf(type, normalized);
        } catch (IllegalArgumentException ignored) {
            return fallback;
        }
    }
}
