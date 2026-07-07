package com.marcosmoreira.domainmodelstudio.application.release;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertTrue;

import java.nio.file.Path;
import java.util.List;
import org.junit.jupiter.api.Test;

/** Guardarraíl del checklist vivo de smoke final y RC local. */
class ReleaseCandidateReadinessChecklistTest {

    @Test
    void checklistShouldKeepProfessionalStageOrder() {
        ReleaseCandidateReadinessChecklist checklist = new ReleaseCandidateReadinessChecklist();

        assertEquals(List.of("RC-01", "RC-02", "RC-03", "RC-04", "RC-05"),
                checklist.stages().stream().map(ReleaseCandidateStage::code).toList());
        assertEquals("Base automatizada verde", checklist.stages().get(0).title());
        assertEquals("Cierre RC local", checklist.stages().get(4).title());
    }

    @Test
    void checklistShouldExposeCurrentPublicCommandsAndGeneratedEvidence() {
        ReleaseCandidateReadinessChecklist checklist = new ReleaseCandidateReadinessChecklist();

        for (String command : List.of(
                "scripts\\00-verificar-entorno.bat",
                "scripts\\02-ejecutar-tests.bat",
                "scripts\\13-revalidacion-local-completa.bat",
                "scripts\\17-smoke-motor-codigo-uml.bat",
                "scripts\\14-app-image-completa.bat",
                "scripts\\15-msi-completo.bat",
                "scripts\\16-release-candidate.bat")) {
            assertTrue(checklist.publicCommands().contains(command), () -> "Falta comando vigente: " + command);
        }

        for (String generated : List.of(
                "target/smoke-render/SMOKE_RENDER_AUTOMATICO.md",
                "target/smoke-render/contact_sheet.html",
                "dist/staging/APP_IMAGE_MANIFEST.txt",
                "dist/installer/MSI_MANIFEST.txt",
                "dist/release/RELEASE_CANDIDATE_MANIFEST.txt")) {
            assertTrue(checklist.generatedEvidencePaths().contains(generated), () -> "Falta evidencia generada: " + generated);
        }
    }

    @Test
    void sourceControlledEvidenceShouldExistInRepositoryAndReportsShouldNotAutoApprove() {
        ReleaseCandidateReadinessChecklist checklist = new ReleaseCandidateReadinessChecklist();

        assertTrue(checklist.auditSourceControlledFiles(Path.of(".")).isEmpty(),
                () -> "El checklist RC tiene evidencias versionadas faltantes o reportes inseguros: "
                        + checklist.auditSourceControlledFiles(Path.of(".")));
    }
}
