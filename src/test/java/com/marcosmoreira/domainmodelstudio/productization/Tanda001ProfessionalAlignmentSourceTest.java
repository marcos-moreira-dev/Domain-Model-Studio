package com.marcosmoreira.domainmodelstudio.productization;

import static org.junit.jupiter.api.Assertions.assertAll;
import static org.junit.jupiter.api.Assertions.assertTrue;

import java.io.IOException;
import java.nio.charset.StandardCharsets;
import java.nio.file.Files;
import java.nio.file.Path;
import org.junit.jupiter.api.Test;

class Tanda001ProfessionalAlignmentSourceTest {

    @Test
    void professionalAlignmentAuditIsDocumentedAndExecutable() throws IOException {
        String auditService = read("src/main/java/com/marcosmoreira/domainmodelstudio/application/alignment/ProfessionalAlignmentAuditService.java");
        String plan = read("docs/tandas/TANDA_001_ALINEACION_PROFESIONAL_AUDITORIA_EJECUTABLE.md");

        assertAll(
                () -> assertTrue(auditService.contains("auditOfficialCatalog")),
                () -> assertTrue(auditService.contains("SHOW_VISUAL_OUTPUT")),
                () -> assertTrue(auditService.contains("IMPORT_MARKDOWN")),
                () -> assertTrue(plan.contains("UML Secuencia")),
                () -> assertTrue(plan.contains("C4 Contenedores")),
                () -> assertTrue(plan.contains("Despliegue técnico")),
                () -> assertTrue(plan.contains("Cerrar todos")),
                () -> assertTrue(plan.contains("Criterio de cierre"))
        );
    }

    @Test
    void closeAllProjectCommandHasSourceGuards() throws IOException {
        String shellView = read("src/main/java/com/marcosmoreira/domainmodelstudio/presentation/shell/MainShellView.java");
        String toolbar = read("src/main/java/com/marcosmoreira/domainmodelstudio/presentation/toolbar/GlobalToolbarView.java");
        String handler = read("src/main/java/com/marcosmoreira/domainmodelstudio/presentation/shell/MainShellCommandHandler.java");

        assertAll(
                () -> assertTrue(shellView.contains("Cerrar todos los proyectos")),
                () -> assertTrue(toolbar.contains("Cerrar todos")),
                () -> assertTrue(handler.contains("requestCloseAllProjects")),
                () -> assertTrue(handler.contains("confirmBeforeClosingAllSessions")),
                () -> assertTrue(handler.contains("clearProjectSessions")),
                () -> assertTrue(handler.contains("removeAllProjectTabs"))
        );
    }

    private static String read(String relativePath) throws IOException {
        return Files.readString(Path.of(relativePath), StandardCharsets.UTF_8);
    }
}
