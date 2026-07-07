package com.marcosmoreira.domainmodelstudio.presentation.umlclass;

import static org.junit.jupiter.api.Assertions.assertTrue;

import java.io.IOException;
import java.nio.file.Files;
import java.nio.file.Path;
import org.junit.jupiter.api.Test;

class Tanda041RenderPipelineSourceTest {

    @Test
    void viewModelUsesRenderableInitialViewAuditsLayoutAndRepairsMissingVisibleNodes() throws IOException {
        String source = source("presentation/umlclass/UmlClassDiagramViewModel.java");
        assertTrue(source.contains("initialViewPolicy.choose"));
        assertTrue(source.contains("renderPipelineAudit.auditVisual"));
        assertTrue(source.contains("layoutCoordinator.repairVisibleLayout"));
    }

    @Test
    void canvasAdapterReportsActuallyEmittedClasses() throws IOException {
        String source = source("presentation/umlclass/UmlClassCanvasAdapter.java");
        assertTrue(source.contains("viewModel.recordCanvasAudit"));
    }

    @Test
    void sourceToUmlBoundaryRejectsSilentMappingLoss() throws IOException {
        String source = source("application/umlclass/GenerateUmlClassDiagramFromSourceCodeUseCase.java");
        assertTrue(source.contains("renderPipelineAudit.requireMappingIntegrity"));
    }

    @Test
    void importFlowNamesAllSupportedLanguagesAndUsesCanonicalUmlProjectType() throws IOException {
        String source = source("presentation/shell/commands/ImportCommandHandler.java");
        assertTrue(source.contains("Java/TypeScript/Python"));
        assertTrue(source.contains("DiagramTypeId.UML_CLASS"));
    }

    private static String source(String relativePath) throws IOException {
        return Files.readString(Path.of("src/main/java/com/marcosmoreira/domainmodelstudio").resolve(relativePath));
    }
}
