package com.marcosmoreira.domainmodelstudio.presentation.umlclass;

import static org.junit.jupiter.api.Assertions.assertTrue;

import java.nio.file.Files;
import java.nio.file.Path;
import org.junit.jupiter.api.Test;

class UmlClassVisualExportProtectionSourceTest {

    @Test
    void viewModelGuardsPngAndCreatesScopedSvgProject() throws Exception {
        Path umlPackage = Path.of(
                "src/main/java/com/marcosmoreira/domainmodelstudio/presentation/umlclass");
        String viewModel = Files.readString(umlPackage.resolve("UmlClassDiagramViewModel.java"));
        String coordinator = Files.readString(umlPackage.resolve("UmlClassDiagramLayoutCoordinator.java"));
        String exportController = Files.readString(umlPackage.resolve("UmlClassVisualExportController.java"));

        assertTrue(coordinator.contains("ensurePngExportAllowed(activeVisualCostEstimate(), activeRuntimeMemorySnapshot())"));
        assertTrue(viewModel.contains("currentVisualExportProject()")
                && viewModel.contains("visualExportController.currentVisualExportProject("));
        assertTrue(exportController.contains("exportScopeBuilder.build(currentDocument, selectedView, filtered)"));
    }

    @Test
    void shellExportsSvgFromVisualProjectAndAppliesUmlSafetyPolicy() throws Exception {
        String source = Files.readString(Path.of(
                "src/main/java/com/marcosmoreira/domainmodelstudio/presentation/shell/commands/ExportCommandHandler.java"));

        assertTrue(source.contains("output.visualProject().orElse(project)"));
        assertTrue(source.contains("ensureSvgExportAllowed(visualProject)"));
        assertTrue(source.contains("exportSvgUseCase().export(visualProject"));
    }

    @Test
    void svgWriterBoundsUseOnlyNodesPresentInTheScopedModel() throws Exception {
        String writer = Files.readString(Path.of(
                "src/main/java/com/marcosmoreira/domainmodelstudio/infrastructure/svg/specialized/SpecializedVisualSvgWriter.java"));
        String geometry = Files.readString(Path.of(
                "src/main/java/com/marcosmoreira/domainmodelstudio/infrastructure/svg/specialized/SpecializedSvgGeometry.java"));

        assertTrue(writer.contains("bounds(layout, nodeIndex)"));
        assertTrue(geometry.contains("!nodeIndex.containsKey(node.elementId())"));
    }
}
