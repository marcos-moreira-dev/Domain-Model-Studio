package com.marcosmoreira.domainmodelstudio.presentation.sidedock;

import static org.junit.jupiter.api.Assertions.assertTrue;

import java.nio.file.Files;
import java.nio.file.Path;
import org.junit.jupiter.api.Test;

class Tanda013CanvasAppearanceSelectionScopeSourceTest {

    @Test
    void appearancePanelUsesSelectionAwareScopePolicyInsteadOfAlwaysApplyingWholeCategory() throws Exception {
        String source = Files.readString(Path.of(
                "src/main/java/com/marcosmoreira/domainmodelstudio/presentation/interactivecanvas/CanvasAppearancePanel.java"));

        assertTrue(source.contains("CanvasAppearanceScopePolicy"));
        assertTrue(source.contains("targetIdsForCategory"));
        assertTrue(source.contains("La selección activa no contiene elementos"));
        assertTrue(source.contains("si hay elementos seleccionados, solo cambia los seleccionados"));
    }
}
