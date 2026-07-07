package com.marcosmoreira.domainmodelstudio.application.sourcecode.semantic;

import java.nio.file.Files;
import java.nio.file.Path;
import org.junit.jupiter.api.Test;
import static org.junit.jupiter.api.Assertions.*;

class Tanda030SemanticRiskDialogSourceTest {
    @Test
    void previewDialogExposesTechnologyRiskReviewBeforeGeneratingUml() throws Exception {
        String dialog = Files.readString(Path.of(
                "src/main/java/com/marcosmoreira/domainmodelstudio/presentation/dialogs/SourceCodeImportPreviewDialog.java"));
        String pane = Files.readString(Path.of(
                "src/main/java/com/marcosmoreira/domainmodelstudio/presentation/dialogs/SemanticTechnologyRiskPane.java"));
        assertTrue(dialog.contains("SemanticTechnologyRiskPane"));
        assertTrue(dialog.contains("Tecnologías y riesgo"));
        assertTrue(pane.contains("semántica estándar del lenguaje"));
        assertTrue(pane.contains("Coincidencia de catálogo"));
        assertFalse(pane.contains("statusBar"));
    }

    @Test
    void bootstrapWiresInventoryAndSemanticReviewerIntoPreview() throws Exception {
        String factory = Files.readString(Path.of(
                "src/main/java/com/marcosmoreira/domainmodelstudio/bootstrap/ApplicationServicesFactory.java"));
        String preview = Files.readString(Path.of(
                "src/main/java/com/marcosmoreira/domainmodelstudio/application/sourcecode/PreviewSourceCodeImportUseCase.java"));
        assertTrue(factory.contains("FileSystemSourceTechnologyInventory"));
        assertTrue(factory.contains("ReviewSemanticTechnologiesUseCase"));
        assertTrue(preview.contains("semanticTechnologyReviewer.review"));
        assertTrue(preview.contains("semantic.reviews()"));
    }
}
