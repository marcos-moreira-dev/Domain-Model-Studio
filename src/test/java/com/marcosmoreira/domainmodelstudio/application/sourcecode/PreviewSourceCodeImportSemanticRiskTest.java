package com.marcosmoreira.domainmodelstudio.application.sourcecode;

import com.marcosmoreira.domainmodelstudio.application.sourcecode.semantic.*;
import java.nio.file.Path;
import java.time.LocalDate;
import java.util.List;
import java.util.Map;
import org.junit.jupiter.api.Test;
import static org.junit.jupiter.api.Assertions.*;

class PreviewSourceCodeImportSemanticRiskTest {
    @Test
    void previewCarriesUnknownStructuralRiskWithoutBlockingGenericAnalysis() {
        SourceDirectoryScannerPort scanner = request -> new SourceScanResult(List.of(), List.of(), List.of(), List.of());
        SourceTechnologyInventoryPort inventory = (request, scan) -> new SourceTechnologyInventory(
                request.projectRoot(),
                List.of(new DetectedSourceTechnology(
                        "custom-orm-x", "custom-orm-x", "backend", SourceLanguage.PYTHON,
                        "1.0", true, List.of(new SourceTechnologyEvidence(
                                SourceTechnologyEvidenceKind.STRUCTURAL_SIGNAL, "requirements.txt", "custom-orm-x")))),
                List.of());
        SemanticSupportCatalog catalog = new SemanticSupportCatalog(
                new SemanticSupportCatalogMetadata("semantic", 1, "r1", LocalDate.now(), ""), List.of());
        ReviewSemanticTechnologiesUseCase reviewer = new ReviewSemanticTechnologiesUseCase(
                inventory, new ResolveSemanticTechnologySupportUseCase(catalog));
        PreviewSourceCodeImportUseCase previewer = new PreviewSourceCodeImportUseCase(
                scanner, null, null, null, reviewer);

        SourceCodeImportPreview preview = previewer.preview(SourceCodeImportRequest.flexible(Path.of(".")));

        assertEquals(1, preview.semanticTechnologyReviews().size());
        assertTrue(preview.hasSemanticRisks());
        assertEquals(1, preview.semanticAttentionCount());
        assertTrue(preview.semanticTechnologyReviews().getFirst().requiresAttention());
    }
}
