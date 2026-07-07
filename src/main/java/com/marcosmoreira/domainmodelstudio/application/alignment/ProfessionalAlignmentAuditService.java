package com.marcosmoreira.domainmodelstudio.application.alignment;

import com.marcosmoreira.domainmodelstudio.application.catalog.DefaultDiagramTypeDefinitions;
import com.marcosmoreira.domainmodelstudio.application.catalog.DiagramTypeOfficialDefinition;
import com.marcosmoreira.domainmodelstudio.domain.catalog.DiagramCapability;
import com.marcosmoreira.domainmodelstudio.domain.catalog.DiagramCapabilitySet;
import com.marcosmoreira.domainmodelstudio.domain.catalog.DiagramSupportStatus;
import java.util.ArrayList;
import java.util.List;
import java.util.Objects;

/**
 * Auditoría ejecutable de alineación profesional del catálogo de producto.
 *
 * <p>Esta clase no reemplaza los smoke visuales. Su función es bloquear promesas incoherentes antes
 * de llegar a la UI: si un tipo visible dice que importa Markdown, exporta diagramas o ofrece recursos
 * IA, debe declarar las piezas mínimas que sostienen esa promesa.</p>
 */
public final class ProfessionalAlignmentAuditService {

    public ProfessionalAlignmentAuditReport auditOfficialCatalog() {
        return audit(DefaultDiagramTypeDefinitions.all());
    }

    public ProfessionalAlignmentAuditReport audit(List<DiagramTypeOfficialDefinition> definitions) {
        Objects.requireNonNull(definitions, "definitions");
        List<ProfessionalAlignmentFinding> findings = new ArrayList<>();
        for (DiagramTypeOfficialDefinition definition : definitions) {
            auditAvailableType(definition, findings);
            auditMarkdownContract(definition, findings);
            auditOutputContract(definition, findings);
            auditHelpAndIaContract(definition, findings);
            auditOfficialExampleContract(definition, findings);
        }
        return new ProfessionalAlignmentAuditReport(findings);
    }

    private static void auditAvailableType(
            DiagramTypeOfficialDefinition definition,
            List<ProfessionalAlignmentFinding> findings
    ) {
        if (definition.supportStatus() != DiagramSupportStatus.AVAILABLE) {
            return;
        }
        DiagramCapabilitySet capabilities = definition.capabilities();
        require(definition, findings, "ALN-001", capabilities.has(DiagramCapability.CREATE_PROJECT),
                ProfessionalAlignmentSeverity.BLOCKER, "Un tipo disponible debe poder crearse desde el producto.");
        require(definition, findings, "ALN-002", capabilities.has(DiagramCapability.SAVE_DMS),
                ProfessionalAlignmentSeverity.BLOCKER, "Un tipo disponible debe poder guardarse como .dms.");
        require(definition, findings, "ALN-003", capabilities.has(DiagramCapability.LOAD_DMS),
                ProfessionalAlignmentSeverity.BLOCKER, "Un tipo disponible debe poder reabrirse desde .dms.");
        require(definition, findings, "ALN-004", !definition.toolbarPolicyId().isBlank(),
                ProfessionalAlignmentSeverity.HIGH, "Un tipo disponible debe declarar política de toolbar/workspace.");
    }

    private static void auditMarkdownContract(
            DiagramTypeOfficialDefinition definition,
            List<ProfessionalAlignmentFinding> findings
    ) {
        DiagramCapabilitySet capabilities = definition.capabilities();
        if (capabilities.has(DiagramCapability.IMPORT_MARKDOWN)) {
            require(definition, findings, "ALN-010", !definition.grammarResourceId().isBlank(),
                    ProfessionalAlignmentSeverity.BLOCKER, "Importar Markdown exige gramática oficial declarada.");
            require(definition, findings, "ALN-011", !definition.minimalExampleResource().isBlank(),
                    ProfessionalAlignmentSeverity.HIGH, "Importar Markdown exige ejemplo mínimo oficial para regresión y ayuda IA.");
        }
        if (capabilities.has(DiagramCapability.EXPORT_MARKDOWN)) {
            require(definition, findings, "ALN-012", capabilities.has(DiagramCapability.IMPORT_MARKDOWN),
                    ProfessionalAlignmentSeverity.MEDIUM, "Exportar Markdown sin importación requiere justificación explícita.");
        }
    }

    private static void auditOutputContract(
            DiagramTypeOfficialDefinition definition,
            List<ProfessionalAlignmentFinding> findings
    ) {
        DiagramCapabilitySet capabilities = definition.capabilities();
        boolean visual = capabilities.has(DiagramCapability.SHOW_VISUAL_OUTPUT);
        boolean document = capabilities.has(DiagramCapability.SHOW_DOCUMENT_OUTPUT);
        require(definition, findings, "ALN-020", visual || document || !definition.supportStatus().equals(DiagramSupportStatus.AVAILABLE),
                ProfessionalAlignmentSeverity.HIGH, "Un tipo disponible debe exponer salida visual o documental.");
        if (visual) {
            require(definition, findings, "ALN-021", capabilities.has(DiagramCapability.EXPORT_PNG),
                    ProfessionalAlignmentSeverity.HIGH, "Una salida visual debe exportar PNG para revisión rápida.");
            require(definition, findings, "ALN-022", capabilities.has(DiagramCapability.EXPORT_SVG),
                    ProfessionalAlignmentSeverity.HIGH, "Una salida visual debe exportar SVG documental/vectorial.");
            require(definition, findings, "ALN-023", capabilities.has(DiagramCapability.EXPORT_MARKDOWN),
                    ProfessionalAlignmentSeverity.HIGH, "Una salida visual debe preservar Markdown revisable.");
        }
        boolean imageExportable = capabilities.has(DiagramCapability.EXPORT_PNG)
                || capabilities.has(DiagramCapability.EXPORT_SVG);
        if (document && !visual && !imageExportable) {
            require(definition, findings, "ALN-024", capabilities.has(DiagramCapability.EXPORT_MARKDOWN),
                    ProfessionalAlignmentSeverity.HIGH, "Una salida documental debe exportar Markdown.");
            require(definition, findings, "ALN-025", capabilities.has(DiagramCapability.EXPORT_PDF),
                    ProfessionalAlignmentSeverity.HIGH, "Una salida documental pura debe exportar PDF.");
        }
    }

    private static void auditHelpAndIaContract(
            DiagramTypeOfficialDefinition definition,
            List<ProfessionalAlignmentFinding> findings
    ) {
        DiagramCapabilitySet capabilities = definition.capabilities();
        if (capabilities.has(DiagramCapability.THEORY_HELP)) {
            require(definition, findings, "ALN-030", !definition.theoryTopicId().isBlank(),
                    ProfessionalAlignmentSeverity.MEDIUM, "La ayuda teórica exige tema académico declarado.");
        }
        if (capabilities.has(DiagramCapability.AI_RESOURCES)) {
            require(definition, findings, "ALN-031", !definition.grammarResourceId().isBlank(),
                    ProfessionalAlignmentSeverity.HIGH, "Los recursos IA deben anclarse a una gramática oficial.");
            require(definition, findings, "ALN-032", definition.hasOfficialExample(),
                    ProfessionalAlignmentSeverity.MEDIUM, "Los recursos IA deben tener un ejemplo gordito importable o revisable.");
        }
    }

    private static void auditOfficialExampleContract(
            DiagramTypeOfficialDefinition definition,
            List<ProfessionalAlignmentFinding> findings
    ) {
        if (!definition.officialExampleImportable()) {
            return;
        }
        require(definition, findings, "ALN-040", definition.hasOfficialExample(),
                ProfessionalAlignmentSeverity.HIGH, "Un ejemplo marcado como importable debe tener recurso oficial.");
        require(definition, findings, "ALN-041", definition.capabilities().has(DiagramCapability.IMPORT_MARKDOWN),
                ProfessionalAlignmentSeverity.HIGH, "Un ejemplo importable exige capacidad de importación Markdown.");
    }

    private static void require(
            DiagramTypeOfficialDefinition definition,
            List<ProfessionalAlignmentFinding> findings,
            String code,
            boolean condition,
            ProfessionalAlignmentSeverity severity,
            String message
    ) {
        if (condition) {
            return;
        }
        findings.add(new ProfessionalAlignmentFinding(code, definition.id(), severity, message));
    }
}
