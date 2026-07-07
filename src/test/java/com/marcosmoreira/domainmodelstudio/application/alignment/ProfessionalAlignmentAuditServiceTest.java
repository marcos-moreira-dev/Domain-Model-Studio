package com.marcosmoreira.domainmodelstudio.application.alignment;

import static org.junit.jupiter.api.Assertions.assertAll;
import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertFalse;
import static org.junit.jupiter.api.Assertions.assertTrue;

import com.marcosmoreira.domainmodelstudio.application.catalog.DiagramTypeOfficialDefinition;
import com.marcosmoreira.domainmodelstudio.domain.catalog.DiagramCapability;
import com.marcosmoreira.domainmodelstudio.domain.catalog.DiagramCapabilitySet;
import com.marcosmoreira.domainmodelstudio.domain.catalog.DiagramCategoryId;
import com.marcosmoreira.domainmodelstudio.domain.catalog.DiagramSupportStatus;
import com.marcosmoreira.domainmodelstudio.domain.catalog.DiagramTypeId;
import com.marcosmoreira.domainmodelstudio.domain.catalog.DiagramWorkspaceKind;
import java.util.List;
import org.junit.jupiter.api.Test;

class ProfessionalAlignmentAuditServiceTest {

    private final ProfessionalAlignmentAuditService service = new ProfessionalAlignmentAuditService();

    @Test
    void officialCatalogPassesExecutableProfessionalAlignmentAudit() {
        ProfessionalAlignmentAuditReport report = service.auditOfficialCatalog();

        assertAll(
                () -> assertTrue(report.passed(), () -> "Hallazgos inesperados: " + report.findings()),
                () -> assertFalse(report.hasBlockers()),
                () -> assertEquals(0, report.findings().size())
        );
    }

    @Test
    void visualTypeWithoutRealVisualExportsIsReported() {
        DiagramTypeOfficialDefinition broken = definition(
                DiagramCapability.CREATE_PROJECT,
                DiagramCapability.IMPORT_MARKDOWN,
                DiagramCapability.SHOW_VISUAL_OUTPUT,
                DiagramCapability.EXPORT_MARKDOWN,
                DiagramCapability.SAVE_DMS,
                DiagramCapability.LOAD_DMS,
                DiagramCapability.AI_RESOURCES,
                DiagramCapability.THEORY_HELP);

        ProfessionalAlignmentAuditReport report = service.audit(List.of(broken));

        assertAll(
                () -> assertFalse(report.passed()),
                () -> assertTrue(hasCode(report, "ALN-021")),
                () -> assertTrue(hasCode(report, "ALN-022"))
        );
    }

    @Test
    void markdownImportWithoutGrammarIsABlocker() {
        DiagramTypeOfficialDefinition broken = new DiagramTypeOfficialDefinition(
                DiagramTypeId.of("broken-md"),
                "Tipo roto",
                DiagramCategoryId.BUSINESS_ANALYSIS,
                DiagramSupportStatus.AVAILABLE,
                DiagramCapabilitySet.of(
                        DiagramCapability.CREATE_PROJECT,
                        DiagramCapability.IMPORT_MARKDOWN,
                        DiagramCapability.SHOW_DOCUMENT_OUTPUT,
                        DiagramCapability.EXPORT_MARKDOWN,
                        DiagramCapability.EXPORT_PDF,
                        DiagramCapability.SAVE_DMS,
                        DiagramCapability.LOAD_DMS),
                DiagramWorkspaceKind.LOGICAL_BUSINESS_DOCUMENT,
                "Tipo artificial para probar el auditor.",
                "broken-topic",
                "",
                "broken-toolbar",
                "diagramas/broken_minimo.md",
                "",
                "",
                "",
                "",
                false);

        ProfessionalAlignmentAuditReport report = service.audit(List.of(broken));

        assertAll(
                () -> assertTrue(report.hasBlockers()),
                () -> assertEquals(1, report.countBySeverity(ProfessionalAlignmentSeverity.BLOCKER)),
                () -> assertTrue(hasCode(report, "ALN-010"))
        );
    }

    private static boolean hasCode(ProfessionalAlignmentAuditReport report, String code) {
        return report.findings().stream().anyMatch(finding -> finding.code().equals(code));
    }

    private static DiagramTypeOfficialDefinition definition(DiagramCapability... capabilities) {
        return new DiagramTypeOfficialDefinition(
                DiagramTypeId.of("broken-visual"),
                "Visual roto",
                DiagramCategoryId.SOFTWARE_ARCHITECTURE,
                DiagramSupportStatus.AVAILABLE,
                DiagramCapabilitySet.of(capabilities),
                DiagramWorkspaceKind.ARCHITECTURE_DIAGRAM,
                "Tipo artificial para probar salidas visuales.",
                "broken-topic",
                "broken-grammar",
                "broken-toolbar",
                "diagramas/broken_minimo.md",
                "broken-example",
                "Broken — ejemplo",
                "diagramas/broken_gordito.md",
                "Ejemplo artificial.",
                true);
    }
}
