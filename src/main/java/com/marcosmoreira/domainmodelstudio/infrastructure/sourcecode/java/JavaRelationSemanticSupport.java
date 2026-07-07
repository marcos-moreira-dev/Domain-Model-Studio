package com.marcosmoreira.domainmodelstudio.infrastructure.sourcecode.java;

import com.marcosmoreira.domainmodelstudio.application.sourcecode.ParsedCodeMetadataKeys;
import com.marcosmoreira.domainmodelstudio.application.sourcecode.ParsedCodeRelationKind;
import com.marcosmoreira.domainmodelstudio.application.sourcecode.semantic.SourceCodeRelationInferencePolicy;
import com.marcosmoreira.domainmodelstudio.application.sourcecode.semantic.SourceCodeSemanticAssertion;
import java.util.Map;

/** Traduce patrones de relación Java a la política transversal sin engordar el extractor AST. */
final class JavaRelationSemanticSupport {

    private JavaRelationSemanticSupport() {
    }

    static SourceCodeSemanticAssertion assertionFor(Map<String, String> metadata,
                                                     ParsedCodeRelationKind kind,
                                                     String evidence) {
        Map<String, String> safe = metadata == null ? Map.of() : metadata;
        String pattern = safe.getOrDefault(ParsedCodeMetadataKeys.RELATION_SOURCE_PATTERN, "");
        String member = safe.getOrDefault(ParsedCodeMetadataKeys.RELATION_SOURCE_MEMBER, "");
        String type = safe.getOrDefault(ParsedCodeMetadataKeys.RELATION_SOURCE_TYPE, "");
        if ("constructor-parameter".equals(pattern)) {
            return SourceCodeRelationInferencePolicy.constructorParameter(member, type);
        }
        if ("method-signature".equals(pattern)) {
            return SourceCodeRelationInferencePolicy.methodSignature(member, type);
        }
        return SourceCodeRelationInferencePolicy.languageAst(evidence);
    }
}
