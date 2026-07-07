package com.marcosmoreira.domainmodelstudio.application.sourcecode.semantic;

import com.marcosmoreira.domainmodelstudio.application.sourcecode.ParsedCodeMetadataKeys;

import java.util.LinkedHashMap;
import java.util.List;
import java.util.Map;

/**
 * Jerarquía transversal de evidencia para relaciones código→UML.
 *
 * <p>La existencia de una relación se apoya primero en señales del lenguaje o APIs estructurales
 * explícitas. Las convenciones nominales se conservan como candidatas revisables, pero no se dibujan
 * como conectores UML normales por defecto.</p>
 */
public final class SourceCodeRelationInferencePolicy {

    private SourceCodeRelationInferencePolicy() {
    }

    public static SourceCodeSemanticAssertion languageAst(String reason) {
        return confirmed(SourceCodeSemanticEvidenceKind.LANGUAGE_AST, SourceCodeSemanticConfidence.HIGH, reason);
    }

    public static SourceCodeSemanticAssertion fieldType(String memberName, String typeName) {
        return SourceCodeSemanticContractPolicy.fieldTypeAssertion(memberName, typeName);
    }

    public static SourceCodeSemanticAssertion constructorParameter(String memberName, String typeName) {
        return confirmed(SourceCodeSemanticEvidenceKind.CONSTRUCTOR_PARAMETER, SourceCodeSemanticConfidence.HIGH,
                "El parámetro de constructor '" + normalize(memberName) + "' declara tipo '" + normalize(typeName) + "'.");
    }

    public static SourceCodeSemanticAssertion methodSignature(String memberName, String typeName) {
        return confirmed(SourceCodeSemanticEvidenceKind.METHOD_SIGNATURE, SourceCodeSemanticConfidence.MEDIUM,
                "La firma del método '" + normalize(memberName) + "' referencia tipo '" + normalize(typeName) + "'.");
    }

    public static SourceCodeSemanticAssertion annotation(String reason) {
        return confirmed(SourceCodeSemanticEvidenceKind.ANNOTATION, SourceCodeSemanticConfidence.HIGH, reason);
    }

    public static SourceCodeSemanticAssertion frameworkApiExact(String reason) {
        return confirmed(SourceCodeSemanticEvidenceKind.FRAMEWORK_API, SourceCodeSemanticConfidence.HIGH, reason);
    }

    public static SourceCodeSemanticAssertion frameworkApiApproximate(String reason) {
        return candidate(SourceCodeSemanticEvidenceKind.FRAMEWORK_API, SourceCodeSemanticConfidence.MEDIUM, reason);
    }

    public static SourceCodeSemanticAssertion namingConvention(String reason) {
        return SourceCodeSemanticContractPolicy.namingConventionAssertion(reason);
    }

    public static Map<String, String> apply(Map<String, String> metadata,
                                             SourceCodeSemanticAssertion assertion) {
        LinkedHashMap<String, String> out = new LinkedHashMap<>(metadata == null ? Map.of() : metadata);
        SourceCodeSemanticAssertion safe = assertion == null
                ? SourceCodeSemanticAssertion.unresolved("No se proporcionó afirmación semántica.")
                : assertion;
        out.put(ParsedCodeMetadataKeys.SEMANTIC_ASSERTION_STATUS, safe.status().name());
        out.put(ParsedCodeMetadataKeys.RELATION_CONFIDENCE, safe.parsedCodeConfidence().name());
        out.put(ParsedCodeMetadataKeys.RELATION_DISPLAY_POLICY, displayPolicyFor(safe).name());
        out.put(ParsedCodeMetadataKeys.RELATION_EVIDENCE_SCORE,
                Integer.toString(safe.parsedCodeConfidence().score()));
        out.put(ParsedCodeMetadataKeys.SEMANTIC_EVIDENCE_KIND, primaryEvidenceKind(safe).name());
        if (!safe.reason().isBlank()) {
            out.putIfAbsent(ParsedCodeMetadataKeys.RELATION_EVIDENCE, safe.reason());
        }
        return Map.copyOf(out);
    }

    public static SourceCodeRelationDisplayPolicy displayPolicyFor(SourceCodeSemanticAssertion assertion) {
        if (assertion == null) {
            return SourceCodeRelationDisplayPolicy.REVIEW_ONLY;
        }
        return switch (assertion.status()) {
            case CONFIRMED -> SourceCodeRelationDisplayPolicy.DEFAULT;
            case CANDIDATE, UNRESOLVED -> SourceCodeRelationDisplayPolicy.REVIEW_ONLY;
            case IGNORED -> SourceCodeRelationDisplayPolicy.HIDDEN;
        };
    }

    /** Compatibilidad: relaciones antiguas sin contrato explícito siguen visibles. */
    public static boolean visibleByDefault(Map<String, String> metadata) {
        if (metadata == null || metadata.isEmpty()) {
            return true;
        }
        String configured = normalize(metadata.get(ParsedCodeMetadataKeys.RELATION_DISPLAY_POLICY));
        if (!configured.isBlank()) {
            try {
                return SourceCodeRelationDisplayPolicy.valueOf(configured).equals(SourceCodeRelationDisplayPolicy.DEFAULT);
            } catch (IllegalArgumentException ignored) {
                return false;
            }
        }
        String status = normalize(metadata.get(ParsedCodeMetadataKeys.SEMANTIC_ASSERTION_STATUS));
        if (status.isBlank()) {
            return true;
        }
        return SourceCodeSemanticAssertionStatus.CONFIRMED.name().equals(status);
    }

    private static SourceCodeSemanticAssertion confirmed(SourceCodeSemanticEvidenceKind kind,
                                                          SourceCodeSemanticConfidence confidence,
                                                          String reason) {
        SourceCodeSemanticEvidence evidence = SourceCodeSemanticEvidence.of(kind, normalize(reason), confidence);
        return SourceCodeSemanticContractPolicy.assertionFromEvidence(List.of(evidence));
    }

    private static SourceCodeSemanticAssertion candidate(SourceCodeSemanticEvidenceKind kind,
                                                          SourceCodeSemanticConfidence confidence,
                                                          String reason) {
        SourceCodeSemanticEvidence evidence = SourceCodeSemanticEvidence.of(kind, normalize(reason), confidence);
        return new SourceCodeSemanticAssertion(SourceCodeSemanticAssertionStatus.CANDIDATE, confidence,
                normalize(reason), List.of(evidence), Map.of());
    }

    private static SourceCodeSemanticEvidenceKind primaryEvidenceKind(SourceCodeSemanticAssertion assertion) {
        return assertion.evidence().isEmpty()
                ? SourceCodeSemanticEvidenceKind.UNKNOWN
                : assertion.evidence().getFirst().kind();
    }

    private static String normalize(String value) {
        return value == null ? "" : value.strip();
    }
}
