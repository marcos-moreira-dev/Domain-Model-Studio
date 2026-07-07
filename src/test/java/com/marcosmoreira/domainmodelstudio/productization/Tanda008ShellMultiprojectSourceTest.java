package com.marcosmoreira.domainmodelstudio.productization;

import static org.junit.jupiter.api.Assertions.assertTrue;

import java.nio.file.Files;
import java.nio.file.Path;
import org.junit.jupiter.api.Test;

/** Candados fuente de la Tanda 008: shell multiproyecto profesional. */
class Tanda008ShellMultiprojectSourceTest {

    @Test
    void fileMenuAndGlobalToolbarExposeSaveAllAndCloseAll() throws Exception {
        String view = Files.readString(Path.of("src/main/java/com/marcosmoreira/domainmodelstudio/presentation/shell/MainShellView.java"));
        String toolbar = Files.readString(Path.of("src/main/java/com/marcosmoreira/domainmodelstudio/presentation/toolbar/GlobalToolbarView.java"));
        String toolbarVm = Files.readString(Path.of("src/main/java/com/marcosmoreira/domainmodelstudio/presentation/toolbar/MainToolbarViewModel.java"));

        assertTrue(view.contains("Guardar todos los proyectos"));
        assertTrue(view.contains("viewModel::saveAllProjects"));
        assertTrue(toolbar.contains("Guardar todo"));
        assertTrue(toolbar.contains("viewModel::saveAllProjects"));
        assertTrue(toolbarVm.contains("requestSaveAllProjects"));
    }

    @Test
    void commandHandlerUsesBulkCloseDecisionInsteadOfDiscardOnlyCloseAll() throws Exception {
        String handler = Files.readString(Path.of("src/main/java/com/marcosmoreira/domainmodelstudio/presentation/shell/MainShellCommandHandler.java"));

        assertTrue(handler.contains("BulkCloseDecision"));
        assertTrue(handler.contains("SAVE_ALL_AND_CLOSE"));
        assertTrue(handler.contains("Guardar todos y cerrar"));
        assertTrue(handler.contains("saveAllDirtyProjects(true)"));
        assertTrue(handler.contains("closeAllProjectSessionsWithoutPrompt"));
    }

    @Test
    void applicationExitOffersSaveAllDiscardAndCancelThroughUnsavedDialog() throws Exception {
        String handler = Files.readString(Path.of("src/main/java/com/marcosmoreira/domainmodelstudio/presentation/shell/MainShellCommandHandler.java"));
        String dialog = Files.readString(Path.of("src/main/java/com/marcosmoreira/domainmodelstudio/presentation/shell/UnsavedChangesDialog.java"));

        assertTrue(handler.contains("unsavedChangesDialog.confirmBeforeApplicationExit(projectSessionCoordinator.sessions())"));
        assertTrue(handler.contains("() -> saveAllDirtyProjects(true)"));
        assertTrue(dialog.contains("Guardar todos y salir"));
        assertTrue(dialog.contains("Salir sin guardar"));
        assertTrue(dialog.contains("return selected == discard"));
    }

    @Test
    void saveAllRestoresActiveSessionWhenItIsAStandaloneAction() throws Exception {
        String handler = Files.readString(Path.of("src/main/java/com/marcosmoreira/domainmodelstudio/presentation/shell/MainShellCommandHandler.java"));

        assertTrue(handler.contains("String originalTabId = projectSessionCoordinator.activeProjectTabId()"));
        assertTrue(handler.contains("restoreActiveSessionAfterBulkSave(originalTabId)"));
        assertTrue(handler.contains("Guardar todos completado"));
    }
}
