package com.marcosmoreira.domainmodelstudio.productization;

import static org.junit.jupiter.api.Assertions.assertFalse;
import static org.junit.jupiter.api.Assertions.assertTrue;

import java.io.IOException;
import java.nio.charset.StandardCharsets;
import java.nio.file.Files;
import java.nio.file.Path;
import java.util.List;
import org.junit.jupiter.api.Test;

/** Guardarraíles fuente de la Tanda 011: smoke final y RC local. */
class Tanda011ReleaseCandidateFinalSourceTest {

    private static final Path REVALIDATION = Path.of("scripts", "13-revalidacion-local-completa.bat");
    private static final Path RC = Path.of("scripts", "16-release-candidate.bat");
    private static final Path VERIFY_DOCS = Path.of("scripts", "internal", "verify-final-smoke-docs.bat");
    private static final Path VERIFY_RC = Path.of("scripts", "internal", "verify-release-candidate.bat");
    private static final Path GUIDE = Path.of("docs", "testeo", "SMOKE_FINAL_RC_LOCAL.md");
    private static final Path REPORT = Path.of("docs", "testeo", "reportes", "REPORTE_SMOKE_FINAL_RC_LOCAL.md");
    private static final Path ALIGNMENT = Path.of("docs", "tandas", "TANDA_011_SMOKE_FINAL_RELEASE_CANDIDATE_LOCAL.md");
    private static final Path RELEASE = Path.of("docs", "release", "RELEASE_CANDIDATE_0_0_1.md");
    private static final Path SCRIPTS_README = Path.of("scripts", "README.md");
    private static final Path MAP = Path.of("docs", "documentacion", "MAPA_DOCUMENTACION_VIVA.md");

    @Test
    void revalidationAndReleaseCandidateShouldVerifyFinalSmokeDocs() throws IOException {
        String revalidation = read(REVALIDATION);
        String rc = read(RC);

        for (String token : List.of(
                "[6/7] Verificar documentos de smoke final RC",
                "scripts\\internal\\verify-final-smoke-docs.bat")) {
            assertTrue(revalidation.contains(token), () -> "Falta verificación final en revalidación: " + token);
        }
        for (String token : List.of(
                "[4/6] Verificar documentos de smoke final RC",
                "[6/6] Verificar paquete release candidate",
                "scripts\\internal\\verify-final-smoke-docs.bat",
                "scripts\\internal\\verify-release-candidate.bat")) {
            assertTrue(rc.contains(token), () -> "Falta etapa final RC: " + token);
        }
    }

    @Test
    void finalSmokeVerifierShouldBlockMissingDocsAndUnsafeAutoApproval() throws IOException {
        String verifier = read(VERIFY_DOCS);

        for (String token : List.of(
                "docs\\testeo\\SMOKE_FINAL_RC_LOCAL.md",
                "docs\\testeo\\reportes\\REPORTE_SMOKE_FINAL_RC_LOCAL.md",
                "docs\\testeo\\reportes\\REPORTE_INSTALABLE_WINDOWS_RC.md",
                "No aprobado hasta completar smoke manual",
                "Aprobado automaticamente",
                "scripts\\16-release-candidate.bat")) {
            assertTrue(verifier.contains(token), () -> "Falta candado smoke final: " + token);
        }
    }

    @Test
    void releaseCandidateVerifierShouldCarryFinalSmokeEvidenceIntoManifest() throws IOException {
        String verifier = read(VERIFY_RC);

        for (String token : List.of(
                "FINAL_SMOKE_GUIDE=docs\\testeo\\SMOKE_FINAL_RC_LOCAL.md",
                "FINAL_SMOKE_REPORT=docs\\testeo\\reportes\\REPORTE_SMOKE_FINAL_RC_LOCAL.md",
                "echo FINAL_SMOKE_GUIDE=%FINAL_SMOKE_GUIDE%",
                "echo FINAL_SMOKE_REPORT=%FINAL_SMOKE_REPORT%")) {
            assertTrue(verifier.contains(token), () -> "Falta evidencia final en manifiesto RC: " + token);
        }
    }

    @Test
    void finalSmokeDocsShouldStartSafeAndDeclareManualDecision() throws IOException {
        String joined = read(GUIDE) + "\n" + read(REPORT) + "\n" + read(ALIGNMENT) + "\n" + read(RELEASE)
                + "\n" + read(SCRIPTS_README) + "\n" + read(MAP);

        for (String token : List.of(
                "scripts\\16-release-candidate.bat",
                "target\\smoke-render\\SMOKE_RENDER_AUTOMATICO.md",
                "dist\\release\\RELEASE_CANDIDATE_MANIFEST.txt",
                "REPORTE_SMOKE_FINAL_RC_LOCAL.md",
                "No aprobado",
                "No aprobado hasta completar smoke manual")) {
            assertTrue(joined.contains(token), () -> "Falta contrato documental final: " + token);
        }
        assertFalse(joined.contains("Aprobado automáticamente"), "No debe existir aprobación automática en docs de cierre.");
    }

    private static String read(Path path) throws IOException {
        return Files.readString(path, StandardCharsets.UTF_8);
    }
}
