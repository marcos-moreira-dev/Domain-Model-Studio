package com.marcosmoreira.domainmodelstudio.application.sourcecode.semantic;

import com.marcosmoreira.domainmodelstudio.application.sourcecode.*;
import java.nio.file.Path;
import java.time.LocalDate;
import java.util.List;
import java.util.Map;
import java.util.Set;
import org.junit.jupiter.api.Test;
import static org.junit.jupiter.api.Assertions.*;

class ReviewSemanticTechnologiesUseCaseTest {
    @Test
    void supportedGenericAndUnknownRiskRemainDistinct() {
        SemanticSupportProfile angular = new SemanticSupportProfile(
                "angular-core", "Angular Core", SourceLanguage.TYPESCRIPT,
                SourceCodeSemanticSupportLevel.STRUCTURAL_SEMANTICS_SUPPORTED,
                Set.of("@angular/core"), List.of(), "", Map.of());
        SemanticSupportCatalog catalog = new SemanticSupportCatalog(
                new SemanticSupportCatalogMetadata("semantic", 1, "r1", LocalDate.now(), ""),
                List.of(angular));
        SourceTechnologyInventoryPort inventory = (request, scan) -> new SourceTechnologyInventory(
                request.projectRoot(), List.of(
                        detection("@angular/core", false),
                        detection("rxjs", false),
                        detection("custom-orm-x", true)), List.of());
        ReviewSemanticTechnologiesUseCase useCase = new ReviewSemanticTechnologiesUseCase(
                inventory, new ResolveSemanticTechnologySupportUseCase(catalog));

        var result = useCase.review(SourceCodeImportRequest.flexible(Path.of(".")),
                new SourceScanResult(List.of(), List.of(), List.of(), List.of()), List.of());

        assertEquals(SourceCodeSemanticSupportLevel.STRUCTURAL_SEMANTICS_SUPPORTED,
                review(result, "angular-core").supportLevel());
        assertEquals(SourceCodeSemanticSupportLevel.DETECTED_GENERIC_ONLY,
                review(result, "rxjs").supportLevel());
        assertEquals(SourceCodeSemanticSupportLevel.UNKNOWN_POTENTIAL_STRUCTURAL_IMPACT,
                review(result, "custom-orm-x").supportLevel());
        assertEquals(1, result.attentionCount());
    }

    private static DetectedSourceTechnology detection(String id, boolean risk) {
        return new DetectedSourceTechnology(id, id, "root", SourceLanguage.TYPESCRIPT,
                "", risk, List.of(new SourceTechnologyEvidence(
                        SourceTechnologyEvidenceKind.BUILD_DESCRIPTOR, "package.json", id)));
    }

    private static SemanticTechnologyReview review(SemanticTechnologyReviewResult result, String id) {
        return result.reviews().stream().filter(value -> value.detection().technologyId().equals(id))
                .findFirst().orElseThrow();
    }
}
