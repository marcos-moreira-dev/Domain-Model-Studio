package com.marcosmoreira.domainmodelstudio.infrastructure.sourcecode.python;

import static org.junit.jupiter.api.Assertions.assertEquals;

import com.marcosmoreira.domainmodelstudio.application.sourcecode.ParsedCodeMetadataKeys;
import com.marcosmoreira.domainmodelstudio.application.sourcecode.ParsedCodeRelationKind;
import java.util.Map;
import org.junit.jupiter.api.Test;

class PythonRelationSemanticSupportTest {

    @Test
    void explicitFieldTypeIsConfirmedWithFieldEvidence() {
        Map<String, String> metadata = PythonRelationSemanticSupport.ensureMetadata(
                Map.of(
                        ParsedCodeMetadataKeys.RELATION_SOURCE_PATTERN, "instance-attribute-type",
                        ParsedCodeMetadataKeys.RELATION_SOURCE_MEMBER, "repository",
                        ParsedCodeMetadataKeys.RELATION_SOURCE_TYPE, "Repository"),
                ParsedCodeRelationKind.ASSOCIATION,
                "Atributo Python tipado.",
                "Repository");

        assertEquals("CONFIRMED", metadata.get(ParsedCodeMetadataKeys.SEMANTIC_ASSERTION_STATUS));
        assertEquals("HIGH", metadata.get(ParsedCodeMetadataKeys.RELATION_CONFIDENCE));
        assertEquals("FIELD_TYPE", metadata.get(ParsedCodeMetadataKeys.SEMANTIC_EVIDENCE_KIND));
        assertEquals("DEFAULT", metadata.get(ParsedCodeMetadataKeys.RELATION_DISPLAY_POLICY));
    }

    @Test
    void constructorParameterIsConfirmedAndMethodSignatureKeepsMediumConfidence() {
        Map<String, String> constructor = PythonRelationSemanticSupport.ensureMetadata(
                Map.of(
                        ParsedCodeMetadataKeys.RELATION_SOURCE_PATTERN, "constructor-parameter",
                        ParsedCodeMetadataKeys.RELATION_SOURCE_MEMBER, "repository"),
                ParsedCodeRelationKind.DEPENDENCY,
                "Parámetro de constructor Python.",
                "Repository");
        Map<String, String> method = PythonRelationSemanticSupport.ensureMetadata(
                Map.of(
                        ParsedCodeMetadataKeys.RELATION_SOURCE_PATTERN, "method-return",
                        ParsedCodeMetadataKeys.RELATION_SOURCE_MEMBER, "find"),
                ParsedCodeRelationKind.DEPENDENCY,
                "Retorno Python tipado.",
                "Order");

        assertEquals("CONSTRUCTOR_PARAMETER", constructor.get(ParsedCodeMetadataKeys.SEMANTIC_EVIDENCE_KIND));
        assertEquals("HIGH", constructor.get(ParsedCodeMetadataKeys.RELATION_CONFIDENCE));
        assertEquals("METHOD_SIGNATURE", method.get(ParsedCodeMetadataKeys.SEMANTIC_EVIDENCE_KIND));
        assertEquals("MEDIUM", method.get(ParsedCodeMetadataKeys.RELATION_CONFIDENCE));
    }

    @Test
    void unknownPatternStaysReviewOnlyInsteadOfBeingPromoted() {
        Map<String, String> metadata = PythonRelationSemanticSupport.ensureMetadata(
                Map.of(ParsedCodeMetadataKeys.RELATION_SOURCE_PATTERN, "name-similarity"),
                ParsedCodeRelationKind.DEPENDENCY,
                "",
                "CustomerService");

        assertEquals("UNRESOLVED", metadata.get(ParsedCodeMetadataKeys.SEMANTIC_ASSERTION_STATUS));
        assertEquals("REVIEW_ONLY", metadata.get(ParsedCodeMetadataKeys.RELATION_DISPLAY_POLICY));
    }
}
