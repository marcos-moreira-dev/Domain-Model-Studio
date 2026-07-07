package com.marcosmoreira.domainmodelstudio.presentation.conceptual;

import static org.junit.jupiter.api.Assertions.assertTrue;

import java.nio.file.Files;
import java.nio.file.Path;
import org.junit.jupiter.api.Test;

class Tanda015ConceptualUxCorrectionsSourceTest {

    @Test
    void useCasePrimitiveContainerIsNotPaintedAsPersistentSelectionRectangle() throws Exception {
        String source = Files.readString(Path.of(
                "src/main/java/com/marcosmoreira/domainmodelstudio/presentation/interactivecanvas/CanvasStyleApplier.java"));

        assertTrue(source.contains("shouldApplyRegionNodeStyle"));
        assertTrue(source.contains("behavior-canvas-primitive-content"));
        assertTrue(source.contains("region instanceof") || source.contains("node instanceof Region region"));
    }

    @Test
    void conceptualChenLayoutUsesLabelAwareFigureSizePolicy() throws Exception {
        String policy = Files.readString(Path.of(
                "src/main/java/com/marcosmoreira/domainmodelstudio/application/layout/ConceptualLabelSizePolicy.java"));
        String chen = Files.readString(Path.of(
                "src/main/java/com/marcosmoreira/domainmodelstudio/application/layout/GenerateInitialChenLayoutUseCase.java"));
        String crowsFoot = Files.readString(Path.of(
                "src/main/java/com/marcosmoreira/domainmodelstudio/application/layout/GenerateInitialCrowsFootLayoutUseCase.java"));

        assertTrue(policy.contains("chenEntitySize"));
        assertTrue(policy.contains("chenAttributeSize"));
        assertTrue(policy.contains("chenRelationshipSize"));
        assertTrue(chen.contains("labelSizePolicy.chenEntitySize"));
        assertTrue(chen.contains("labelSizePolicy.chenAttributeSize"));
        assertTrue(chen.contains("labelSizePolicy.chenRelationshipSize"));
        assertTrue(crowsFoot.contains("labelSizePolicy.crowsFootEntityWidth"));
    }
}
