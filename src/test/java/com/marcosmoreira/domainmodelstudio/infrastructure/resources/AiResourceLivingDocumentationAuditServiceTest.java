package com.marcosmoreira.domainmodelstudio.infrastructure.resources;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertTrue;

import com.marcosmoreira.domainmodelstudio.application.catalog.DefaultDiagramTypeDefinitions;
import com.marcosmoreira.domainmodelstudio.application.resources.AiResourceDescriptor;
import com.marcosmoreira.domainmodelstudio.domain.catalog.DiagramTypeId;
import java.util.List;
import org.junit.jupiter.api.Test;

class AiResourceLivingDocumentationAuditServiceTest {

    private final AiResourceLivingDocumentationAuditService service = new AiResourceLivingDocumentationAuditService();

    @Test
    void officialCatalogResourcesShouldBeAligned() {
        List<AiResourceLivingDocumentationIssue> issues = service.audit(
                DefaultDiagramTypeDefinitions.all(),
                OfficialAiResourceDescriptors.all());

        assertTrue(issues.isEmpty(), () -> "Recursos IA desalineados: " + issues);
    }

    @Test
    void shouldDetectDuplicatedExportableFileName() {
        AiResourceDescriptor one = new AiResourceDescriptor(
                "r1",
                "same.md",
                DiagramTypeId.CONCEPTUAL_MODEL,
                "ai-resources/same.md",
                true,
                false,
                "Uno.");
        AiResourceDescriptor two = new AiResourceDescriptor(
                "r2",
                "same.md",
                DiagramTypeId.DATA_DICTIONARY,
                "ai-resources/same.md",
                true,
                false,
                "Dos.");

        List<AiResourceLivingDocumentationIssue> issues = service.audit(List.of(), List.of(one, two));

        assertEquals("RIA-002", issues.getFirst().code());
    }

    @Test
    void shouldAllowNonExportableAliasToShareFileName() {
        AiResourceDescriptor exported = new AiResourceDescriptor(
                "c4-contexto-contenedores-gramatica",
                "04_c4_contexto_contenedores_gramatica.md",
                DiagramTypeId.C4_CONTEXT,
                "ai-resources/04_c4_contexto_contenedores_gramatica.md",
                true,
                true,
                "Gramática.");
        AiResourceDescriptor alias = new AiResourceDescriptor(
                "c4-contenedores-gramatica-alias",
                "04_c4_contexto_contenedores_gramatica.md",
                DiagramTypeId.C4_CONTAINERS,
                "ai-resources/04_c4_contexto_contenedores_gramatica.md",
                false,
                false,
                "Alias.");

        List<AiResourceLivingDocumentationIssue> issues = service.audit(List.of(), List.of(exported, alias));

        assertTrue(issues.stream().noneMatch(issue -> issue.code().equals("RIA-002")), issues.toString());
    }
}
