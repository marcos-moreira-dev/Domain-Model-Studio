package com.marcosmoreira.domainmodelstudio.infrastructure.sourcecode.python;

import com.marcosmoreira.domainmodelstudio.application.sourcecode.ParsedCodeMetadataKeys;
import com.marcosmoreira.domainmodelstudio.application.sourcecode.ParsedCodeRelationKind;
import com.marcosmoreira.domainmodelstudio.application.sourcecode.semantic.SourceCodeRelationInferencePolicy;
import com.marcosmoreira.domainmodelstudio.application.sourcecode.semantic.SourceCodeSemanticAssertion;
import java.util.Map;

/** Traduce patrones estructurales Python al contrato transversal de evidencia de relaciones. */
final class PythonRelationSemanticSupport {

    private PythonRelationSemanticSupport() {
    }

    static Map<String, String> ensureMetadata(
            Map<String, String> metadata,
            ParsedCodeRelationKind kind,
            String description,
            String targetName
    ) {
        Map<String, String> safe = metadata == null ? Map.of() : metadata;
        SourceCodeSemanticAssertion assertion = assertionFor(
                kind,
                safe.getOrDefault(ParsedCodeMetadataKeys.RELATION_SOURCE_PATTERN, ""),
                safe.getOrDefault(ParsedCodeMetadataKeys.RELATION_SOURCE_MEMBER, ""),
                safe.getOrDefault(ParsedCodeMetadataKeys.RELATION_SOURCE_TYPE, targetName),
                description);
        return SourceCodeRelationInferencePolicy.apply(safe, assertion);
    }

    static SourceCodeSemanticAssertion assertionFor(
            ParsedCodeRelationKind kind,
            String pattern,
            String member,
            String target,
            String description
    ) {
        return switch (normalize(pattern)) {
            case "field-type", "instance-attribute-type", "class-attribute-type",
                    "dataclass-field", "namedtuple-field" ->
                    SourceCodeRelationInferencePolicy.fieldType(member, target);
            case "constructor-parameter" ->
                    SourceCodeRelationInferencePolicy.constructorParameter(member, target);
            case "method-signature", "method-parameter", "method-return" ->
                    SourceCodeRelationInferencePolicy.methodSignature(member, target);
            case "base-class", "type-alias" ->
                    SourceCodeRelationInferencePolicy.languageAst(reason(description, pattern));
            default -> (kind == ParsedCodeRelationKind.EXTENDS || kind == ParsedCodeRelationKind.IMPLEMENTS)
                    ? SourceCodeRelationInferencePolicy.languageAst(reason(description, pattern))
                    : SourceCodeSemanticAssertion.unresolved(
                            "Relación Python sin patrón estructural certificado: " + normalize(pattern));
        };
    }

    private static String reason(String description, String pattern) {
        String safeDescription = normalize(description);
        return safeDescription.isBlank()
                ? "Relación Python confirmada por AST: " + normalize(pattern)
                : safeDescription;
    }

    private static String normalize(String value) {
        return value == null ? "" : value.strip();
    }
}
