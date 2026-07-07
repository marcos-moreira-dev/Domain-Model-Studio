package com.marcosmoreira.domainmodelstudio.productization;

import static org.junit.jupiter.api.Assertions.assertFalse;
import static org.junit.jupiter.api.Assertions.assertTrue;

import java.io.IOException;
import java.nio.charset.StandardCharsets;
import java.nio.file.Files;
import java.nio.file.Path;
import java.util.List;
import org.junit.jupiter.api.Test;

/** Guardarraíles fuente de la Tanda 014: smoke/regresión visual UX. */
class Tanda014UxRegressionSourceTest {

    private static final Path UX_GUIDE = Path.of("docs", "tandas", "SMOKE_UX_REGRESION_VISUAL_TANDA_014.md");
    private static final Path UX_REPORT = Path.of("docs", "tandas", "REPORTE_SMOKE_UX_VISUAL_TANDA_014.md");
    private static final Path ALIGNMENT = Path.of("docs", "tandas", "TANDA_014_SMOKE_REGRESION_VISUAL_UX.md");
    private static final Path VERIFY_UX = Path.of("scripts", "internal", "verify-ux-regression-docs.bat");
    private static final Path VERIFY_FINAL = Path.of("scripts", "internal", "verify-final-smoke-docs.bat");
    private static final Path VERIFY_RC = Path.of("scripts", "internal", "verify-release-candidate.bat");
    private static final Path REVALIDATION = Path.of("scripts", "13-revalidacion-local-completa.bat");
    private static final Path RC = Path.of("scripts", "16-release-candidate.bat");

    @Test
    void uxSmokeDocsShouldCoverSequenceSidebarsExportsAndShell() throws IOException {
        String joined = read(UX_GUIDE) + "\n" + read(UX_REPORT) + "\n" + read(ALIGNMENT);

        for (String token : List.of(
                "UML Secuencia",
                "fila temporal",
                "etiqueta larga",
                "Sidebars",
                "selección activa",
                "sin selección",
                "Exportar SVG",
                "Exportar PNG",
                "Guardar todo",
                "Cerrar todos",
                "No aprobado hasta completar smoke UX manual")) {
            assertTrue(joined.contains(token), () -> "Falta cobertura UX post Tanda 014: " + token);
        }

        assertFalse(joined.contains("Aprobado automáticamente"),
                "La documentación UX no debe aprobar automáticamente el smoke manual.");
    }

    @Test
    void scriptsShouldVerifyUxRegressionDocsBeforeReleaseCandidateManifest() throws IOException {
        String verifyUx = read(VERIFY_UX);
        String finalDocs = read(VERIFY_FINAL);
        String rcVerifier = read(VERIFY_RC);
        String revalidation = read(REVALIDATION);
        String rc = read(RC);

        for (String token : List.of(
                "SMOKE_UX_REGRESION_VISUAL_TANDA_014.md",
                "REPORTE_SMOKE_UX_VISUAL_TANDA_014.md",
                "No aprobado hasta completar smoke UX manual",
                "UML Secuencia",
                "Sidebars",
                "Exportar SVG",
                "Exportar PNG",
                "Guardar todo",
                "Cerrar todos")) {
            assertTrue(verifyUx.contains(token), () -> "Falta candado UX: " + token);
        }

        for (String token : List.of(
                "UX_GUIDE=docs\\tandas\\SMOKE_UX_REGRESION_VISUAL_TANDA_014.md",
                "UX_REPORT=docs\\tandas\\REPORTE_SMOKE_UX_VISUAL_TANDA_014.md")) {
            assertTrue(finalDocs.contains(token), () -> "Smoke final no integra UX: " + token);
        }

        for (String token : List.of(
                "UX_SMOKE_GUIDE=docs\\tandas\\SMOKE_UX_REGRESION_VISUAL_TANDA_014.md",
                "UX_SMOKE_REPORT=docs\\tandas\\REPORTE_SMOKE_UX_VISUAL_TANDA_014.md",
                "echo UX_SMOKE_GUIDE=%UX_SMOKE_GUIDE%",
                "echo UX_SMOKE_REPORT=%UX_SMOKE_REPORT%")) {
            assertTrue(rcVerifier.contains(token), () -> "Manifest RC no integra UX: " + token);
        }

        assertTrue(revalidation.contains("verify-ux-regression-docs.bat"));
        assertTrue(rc.contains("verify-ux-regression-docs.bat"));
    }

    private static String read(Path path) throws IOException {
        return Files.readString(path, StandardCharsets.UTF_8);
    }
}
