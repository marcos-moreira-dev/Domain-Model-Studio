package com.marcosmoreira.domainmodelstudio.application.sourcecode.semantic;

import com.marcosmoreira.domainmodelstudio.application.sourcecode.ParsedCodeRelationSemanticPolicy;
import org.junit.jupiter.api.Test;

import java.util.List;

import static org.junit.jupiter.api.Assertions.*;

class SourceCodeSemanticContractPolicyTest {

    @Test
    void explicitLanguageFieldShouldBeConfirmedWithHighConfidence() {
        SourceCodeSemanticAssertion assertion = SourceCodeSemanticContractPolicy.fieldTypeAssertion("cliente", "Cliente");

        assertEquals(SourceCodeSemanticAssertionStatus.CONFIRMED, assertion.status());
        assertEquals(SourceCodeSemanticConfidence.HIGH, assertion.confidence());
        assertEquals(SourceCodeSemanticEvidenceKind.FIELD_TYPE, assertion.evidence().get(0).kind());
    }

    @Test
    void namingConventionAloneShouldRemainCandidate() {
        SourceCodeSemanticAssertion assertion = SourceCodeSemanticContractPolicy.namingConventionAssertion(
                "ProductoService y ProductoRepository comparten nombre de dominio.");

        assertEquals(SourceCodeSemanticAssertionStatus.CANDIDATE, assertion.status());
        assertEquals(SourceCodeSemanticConfidence.LOW, assertion.confidence());
        assertTrue(assertion.reason().contains("Convención"));
    }

    @Test
    void parsedCodeRelationPolicyShouldMarkNameOnlyDependencyAsCandidate() {
        SourceCodeSemanticAssertion assertion = ParsedCodeRelationSemanticPolicy.assertionForField(
                "clienteRepository", "", List.of());

        assertEquals(SourceCodeSemanticAssertionStatus.CANDIDATE, assertion.status());
        assertEquals(SourceCodeSemanticConfidence.LOW, assertion.confidence());
    }

    @Test
    void parsedCodeRelationPolicyShouldConfirmFrameworkAnnotation() {
        SourceCodeSemanticAssertion assertion = ParsedCodeRelationSemanticPolicy.assertionForField(
                "cliente", "Cliente", List.of("@ManyToOne(optional = false)"));

        assertEquals(SourceCodeSemanticAssertionStatus.CONFIRMED, assertion.status());
        assertEquals(SourceCodeSemanticConfidence.HIGH, assertion.confidence());
        assertEquals(SourceCodeSemanticEvidenceKind.ANNOTATION, assertion.evidence().get(0).kind());
    }

    @Test
    void detectedTechnologyWithoutPluginShouldExposeGenericOnlyCaution() {
        SourceCodeSemanticTechnologySupport support = SourceCodeSemanticContractPolicy.supportForDetectedTechnology(
                "custom-orm", false, false);

        assertEquals(SourceCodeSemanticSupportLevel.DETECTED_GENERIC_ONLY, support.supportLevel());
        assertTrue(support.requiresCaution());
        assertFalse(support.cautionMessage().isBlank());
    }
}
