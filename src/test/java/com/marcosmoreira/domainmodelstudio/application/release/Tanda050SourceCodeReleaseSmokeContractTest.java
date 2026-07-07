package com.marcosmoreira.domainmodelstudio.application.release;

import static org.junit.jupiter.api.Assertions.assertFalse;
import static org.junit.jupiter.api.Assertions.assertTrue;

import java.io.IOException;
import java.nio.charset.StandardCharsets;
import java.nio.file.Files;
import java.nio.file.Path;
import org.junit.jupiter.api.Test;

/** Guardarraíl de cierre de la Tanda 050 para documentación viva y smoke focal del motor. */
class Tanda050SourceCodeReleaseSmokeContractTest {

    @Test
    void sourceCodeSmokeShouldBeVersionedAndIntegratedIntoRevalidation() throws IOException {
        String publicSmoke = read("scripts/17-smoke-motor-codigo-uml.bat");
        String verifier = read("scripts/internal/verify-sourcecode-release-contract.bat");
        String revalidation = read("scripts/13-revalidacion-local-completa.bat");

        assertTrue(publicSmoke.contains("verify-sourcecode-release-contract.bat"));
        assertTrue(publicSmoke.contains("Tanda038GoldenSnapshotsTest"));
        assertTrue(publicSmoke.contains("Tanda039FullStackJavaTypeScriptPythonRegressionTest"));
        assertTrue(publicSmoke.contains("Tanda046CompatibilityParityCorpusRegressionTest"));
        assertTrue(publicSmoke.contains("Tanda049ReproducibilityManifestTest"));
        assertTrue(verifier.contains("compatibility-parity-v1\\MATRIX.md"));
        assertTrue(verifier.contains("golden-snapshots-v2\\expected"));
        assertTrue(revalidation.contains("[5/7] Smoke focal motor codigo a UML"));
        assertTrue(revalidation.contains("scripts\\17-smoke-motor-codigo-uml.bat"));
    }

    @Test
    void livingDocumentationShouldExposeCurrentEngineStateWithoutAutoApproval() throws IOException {
        String state = read("docs/sourcecode/ESTADO_MOTOR_CODIGO_UML.md");
        String guide = read("docs/sourcecode/SMOKE_RELEASE_MOTOR_CODIGO_UML.md");
        String current = read("docs/estado/ESTADO_ACTUAL.md");

        for (String language : new String[] {"Java", "TypeScript", "Python"}) {
            assertTrue(state.contains(language), language);
        }
        assertTrue(state.contains("compatibility-parity-v1/MATRIX.md"));
        assertTrue(state.contains("golden-snapshots-v2/expected/"));
        assertTrue(current.contains("vigente después de Tanda 050"));
        assertTrue(guide.contains("No aprobado automaticamente"));
        assertFalse(guide.contains("MSI aprobado automáticamente"));
    }

    @Test
    void releaseChecklistShouldCarrySourceCodeSmokeEvidence() {
        ReleaseCandidateReadinessChecklist checklist = new ReleaseCandidateReadinessChecklist();

        assertTrue(checklist.publicCommands().contains("scripts\\17-smoke-motor-codigo-uml.bat"));
        assertTrue(checklist.sourceControlledEvidencePaths()
                .contains("docs/sourcecode/ESTADO_MOTOR_CODIGO_UML.md"));
        assertTrue(checklist.sourceControlledEvidencePaths()
                .contains("docs/sourcecode/SMOKE_RELEASE_MOTOR_CODIGO_UML.md"));
    }

    private static String read(String path) throws IOException {
        return Files.readString(Path.of(path), StandardCharsets.UTF_8);
    }
}
