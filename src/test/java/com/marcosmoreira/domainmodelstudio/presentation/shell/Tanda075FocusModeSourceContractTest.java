package com.marcosmoreira.domainmodelstudio.presentation.shell;

import static org.junit.jupiter.api.Assertions.assertTrue;

import java.nio.file.Files;
import java.nio.file.Path;
import org.junit.jupiter.api.Test;

class Tanda075FocusModeSourceContractTest {

    @Test
    void focusModeStaysTransversalAndStatusBarOwnsAStickyToggle() throws Exception {
        String controller = Files.readString(Path.of(
                "src/main/java/com/marcosmoreira/domainmodelstudio/presentation/shell/ShellFocusModeController.java"));
        String shell = Files.readString(Path.of(
                "src/main/java/com/marcosmoreira/domainmodelstudio/presentation/shell/MainShellView.java"));
        String status = Files.readString(Path.of(
                "src/main/java/com/marcosmoreira/domainmodelstudio/presentation/statusbar/StatusBarView.java"));

        assertTrue(controller.contains("stage.setFullScreen(true)"));
        assertTrue(controller.contains("topArea.setVisible(visible)"));
        assertTrue(controller.contains("topArea.setManaged(visible)"));
        assertTrue(shell.contains("focusModeController.activeProperty()"));
        assertTrue(status.contains("Modo concentración"));
        assertTrue(status.contains("active ? \"ON\" : \"OFF\""));
        assertTrue(status.contains("status-focus-mode-glyph"));
        assertTrue(status.contains("setMinWidth(218)"));
        assertTrue(status.contains("ScrollBarPolicy.AS_NEEDED"));
        assertTrue(status.contains("ScrollBarPolicy.NEVER"));
        assertTrue(status.contains("redirectWheelToHorizontalScroll"));
    }
}
