package com.marcosmoreira.domainmodelstudio.infrastructure.sourcecode.typescript;

import com.marcosmoreira.domainmodelstudio.application.sourcecode.ParsedCodeMetadataKeys;
import com.marcosmoreira.domainmodelstudio.application.sourcecode.ParsedCodeRelationKind;
import com.marcosmoreira.domainmodelstudio.application.sourcecode.semantic.SourceCodeRelationInferencePolicy;
import com.marcosmoreira.domainmodelstudio.application.sourcecode.semantic.SourceCodeSemanticAssertion;
import java.util.LinkedHashMap;
import java.util.Map;

/** Traduce patrones TypeScript léxicos y Compiler API al contrato transversal de relaciones. */
public final class TypeScriptRelationSemanticSupport {

    private TypeScriptRelationSemanticSupport() {
    }

    public static Map<String, String> ensureMetadata(Map<String, String> metadata,
                                                     ParsedCodeRelationKind kind,
                                                     String description,
                                                     String targetName) {
        Map<String, String> safe = metadata == null ? Map.of() : metadata;
        if (safe.containsKey(ParsedCodeMetadataKeys.SEMANTIC_ASSERTION_STATUS)) {
            return safe;
        }
        return SourceCodeRelationInferencePolicy.apply(safe, assertionFor(kind,
                safe.getOrDefault(ParsedCodeMetadataKeys.RELATION_SOURCE_PATTERN, ""),
                safe.getOrDefault(ParsedCodeMetadataKeys.RELATION_SOURCE_MEMBER, ""),
                safe.getOrDefault(ParsedCodeMetadataKeys.RELATION_SOURCE_TYPE, targetName), description));
    }

    public static Map<String, String> fieldMetadata(Map<String, String> metadata,
                                                    String memberName,
                                                    String memberType) {
        LinkedHashMap<String, String> out = new LinkedHashMap<>(metadata == null ? Map.of() : metadata);
        out.put(ParsedCodeMetadataKeys.RELATION_SOURCE_MEMBER, memberName == null ? "" : memberName);
        out.put(ParsedCodeMetadataKeys.RELATION_SOURCE_TYPE, memberType == null ? "" : memberType);
        out.put(ParsedCodeMetadataKeys.RELATION_SOURCE_PATTERN, "field-type");
        return SourceCodeRelationInferencePolicy.apply(out,
                SourceCodeRelationInferencePolicy.fieldType(memberName, memberType));
    }

    public static Map<String, String> typeAliasMetadata(Map<String, String> metadata) {
        LinkedHashMap<String, String> out = new LinkedHashMap<>(metadata == null ? Map.of() : metadata);
        out.put(ParsedCodeMetadataKeys.RELATION_SOURCE_PATTERN, "type-alias");
        return SourceCodeRelationInferencePolicy.apply(out, SourceCodeRelationInferencePolicy.languageAst(
                "Referencia estructural explícita dentro de un type alias TypeScript."));
    }

    public static SourceCodeSemanticAssertion assertionFor(ParsedCodeRelationKind kind,
                                                            String pattern,
                                                            String member,
                                                            String target,
                                                            String description) {
        return switch (pattern == null ? "" : pattern) {
            case "constructor-parameter", "constructor-parameter-property" ->
                    SourceCodeRelationInferencePolicy.constructorParameter(member, target);
            case "method-signature" -> SourceCodeRelationInferencePolicy.methodSignature(member, target);
            case "property-type", "field-type" -> SourceCodeRelationInferencePolicy.fieldType(member, target);
            case "type-alias", "extends", "implements" -> SourceCodeRelationInferencePolicy.languageAst(description);
            default -> (kind == ParsedCodeRelationKind.EXTENDS || kind == ParsedCodeRelationKind.IMPLEMENTS)
                    ? SourceCodeRelationInferencePolicy.languageAst(description)
                    : SourceCodeRelationInferencePolicy.frameworkApiApproximate(
                            description == null || description.isBlank()
                                    ? "Relación TypeScript sin patrón certificado." : description);
        };
    }
}
