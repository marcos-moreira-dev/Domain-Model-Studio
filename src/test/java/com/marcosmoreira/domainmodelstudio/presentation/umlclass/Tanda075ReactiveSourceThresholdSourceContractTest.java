package com.marcosmoreira.domainmodelstudio.presentation.umlclass;

import static org.junit.jupiter.api.Assertions.assertTrue;

import java.nio.file.Files;
import java.nio.file.Path;
import org.junit.jupiter.api.Test;

class Tanda075ReactiveSourceThresholdSourceContractTest {

    @Test
    void typedThresholdsCommitAndInvalidateVirtualizedClassCards() throws Exception {
        String toolbar = Files.readString(Path.of(
                "src/main/java/com/marcosmoreira/domainmodelstudio/presentation/toolbar/ContextualToolbarView.java"));
        String adapter = Files.readString(Path.of(
                "src/main/java/com/marcosmoreira/domainmodelstudio/presentation/umlclass/UmlClassCanvasAdapter.java"));

        assertTrue(toolbar.contains("setOnAction(event -> commitThresholdSpinnerEditor(spinner))"));
        assertTrue(toolbar.contains("focusedProperty().addListener"));
        assertTrue(adapter.contains("|sourceSize="));
        assertTrue(adapter.contains("thresholds.warning()"));
        assertTrue(adapter.contains("thresholds.critical()"));
    }
}
