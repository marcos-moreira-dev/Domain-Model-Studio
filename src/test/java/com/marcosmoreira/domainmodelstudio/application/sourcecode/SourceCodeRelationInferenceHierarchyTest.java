package com.marcosmoreira.domainmodelstudio.application.sourcecode;

import com.marcosmoreira.domainmodelstudio.application.sourcecode.semantic.SourceCodeRelationDisplayPolicy;
import com.marcosmoreira.domainmodelstudio.application.sourcecode.semantic.SourceCodeRelationInferencePolicy;
import com.marcosmoreira.domainmodelstudio.application.sourcecode.semantic.SourceCodeSemanticAssertionStatus;
import com.marcosmoreira.domainmodelstudio.application.sourcecode.semantic.SourceCodeSemanticEvidenceKind;
import com.marcosmoreira.domainmodelstudio.application.umlclass.SourceCodeToUmlClassDiagramMapper;
import java.nio.file.Path;
import java.util.List;
import java.util.Map;
import org.junit.jupiter.api.Test;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertFalse;
import static org.junit.jupiter.api.Assertions.assertTrue;

class SourceCodeRelationInferenceHierarchyTest {

    @Test
    void explicitFieldTypeMustWinOverServiceLikeNaming() {
        var assertion = ParsedCodeRelationSemanticPolicy.assertionForField(
                "paymentService", "PaymentService", List.of());

        assertEquals(SourceCodeSemanticAssertionStatus.CONFIRMED, assertion.status());
        assertEquals(SourceCodeSemanticEvidenceKind.FIELD_TYPE, assertion.evidence().getFirst().kind());
    }

    @Test
    void namingOnlyInferenceMustRemainReviewOnly() {
        Map<String, String> metadata = SourceCodeRelationInferencePolicy.apply(Map.of(),
                SourceCodeRelationInferencePolicy.namingConvention("Coincidencia por sufijo Service."));

        assertEquals(SourceCodeSemanticAssertionStatus.CANDIDATE.name(),
                metadata.get(ParsedCodeMetadataKeys.SEMANTIC_ASSERTION_STATUS));
        assertEquals(SourceCodeRelationDisplayPolicy.REVIEW_ONLY.name(),
                metadata.get(ParsedCodeMetadataKeys.RELATION_DISPLAY_POLICY));
        assertFalse(SourceCodeRelationInferencePolicy.visibleByDefault(metadata));
    }

    @Test
    void internalRoleAndNameInferenceMustBeCandidateNotNormalUmlFact() {
        ParsedCodeType controller = type("PedidoController", ParsedCodeTypeRole.BACKEND_CONTROLLER);
        ParsedCodeType service = type("PedidoService", ParsedCodeTypeRole.BACKEND_SERVICE);
        ParsedCodeProject project = project(List.of(controller, service), List.of());

        List<ParsedCodeRelation> inferred = new ParsedCodeInternalRelationInferencePolicy()
                .inferInternalRelations(project);

        assertEquals(1, inferred.size());
        ParsedCodeRelation relation = inferred.getFirst();
        assertEquals(SourceCodeSemanticAssertionStatus.CANDIDATE.name(),
                relation.metadata().get(ParsedCodeMetadataKeys.SEMANTIC_ASSERTION_STATUS));
        assertEquals("LOW", relation.metadata().get(ParsedCodeMetadataKeys.RELATION_CONFIDENCE));
        assertEquals(SourceCodeRelationDisplayPolicy.REVIEW_ONLY.name(),
                relation.metadata().get(ParsedCodeMetadataKeys.RELATION_DISPLAY_POLICY));
    }

    @Test
    void umlMapperMustHideReviewOnlyCandidateButKeepConfirmedRelation() {
        ParsedCodeType controller = type("PedidoController", ParsedCodeTypeRole.BACKEND_CONTROLLER);
        ParsedCodeType service = type("PedidoService", ParsedCodeTypeRole.BACKEND_SERVICE);
        Map<String, String> candidateMetadata = SourceCodeRelationInferencePolicy.apply(Map.of(
                        ParsedCodeMetadataKeys.TARGET_TYPE_ID, service.id(),
                        ParsedCodeMetadataKeys.RESOLVED, "true"),
                SourceCodeRelationInferencePolicy.namingConvention("Coincidencia nominal."));
        ParsedCodeRelation candidate = new ParsedCodeRelation("candidate", controller.id(), service.qualifiedName(),
                ParsedCodeRelationKind.DEPENDENCY, "Candidata.", candidateMetadata);

        Map<String, String> confirmedMetadata = SourceCodeRelationInferencePolicy.apply(Map.of(
                        ParsedCodeMetadataKeys.TARGET_TYPE_ID, service.id(),
                        ParsedCodeMetadataKeys.RESOLVED, "true"),
                SourceCodeRelationInferencePolicy.constructorParameter("service", "PedidoService"));
        ParsedCodeRelation confirmed = new ParsedCodeRelation("confirmed", controller.id(), service.qualifiedName(),
                ParsedCodeRelationKind.DEPENDENCY, "Confirmada.", confirmedMetadata);

        assertEquals(0, new SourceCodeToUmlClassDiagramMapper()
                .map(project(List.of(controller, service), List.of(candidate))).relationCount());
        assertEquals(1, new SourceCodeToUmlClassDiagramMapper()
                .map(project(List.of(controller, service), List.of(confirmed))).relationCount());
    }

    @Test
    void legacyRelationWithoutSemanticContractMustRemainVisibleForBackwardCompatibility() {
        assertTrue(SourceCodeRelationInferencePolicy.visibleByDefault(Map.of()));
    }

    private ParsedCodeProject project(List<ParsedCodeType> types, List<ParsedCodeRelation> relations) {
        return new ParsedCodeProject("Pedidos", List.of(new ParsedCodeSourceRoot(
                "backend", "Backend", Path.of("backend"), SourceRootKind.BACKEND,
                List.of(SourceLanguageVersion.flexible(SourceLanguage.JAVA)))), List.of(), types, relations, List.of());
    }

    private ParsedCodeType type(String simpleName, ParsedCodeTypeRole role) {
        String qualified = "com.acme." + simpleName;
        return new ParsedCodeType("backend:" + qualified, "backend", "", qualified, simpleName,
                ParsedCodeTypeKind.CLASS, Path.of(simpleName + ".java"), "com.acme", List.of(), List.of(), Map.of(
                ParsedCodeMetadataKeys.ROLE, role.id(),
                ParsedCodeMetadataKeys.LANGUAGE, "java",
                ParsedCodeMetadataKeys.SOURCE_ROOT_KIND, "backend"));
    }
}
