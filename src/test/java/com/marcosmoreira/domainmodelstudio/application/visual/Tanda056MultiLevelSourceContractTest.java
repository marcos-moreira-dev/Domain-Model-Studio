package com.marcosmoreira.domainmodelstudio.application.visual;

import static org.junit.jupiter.api.Assertions.assertTrue;

import java.nio.file.Files;
import java.nio.file.Path;
import org.junit.jupiter.api.Test;

class Tanda056MultiLevelSourceContractTest {

    @Test
    void semanticZoomCollapsePersistenceAndProjectedConnectorsStayWiredIntoRealUmlCanvas() throws Exception {
        String viewModel = Files.readString(Path.of(
                "src/main/java/com/marcosmoreira/domainmodelstudio/presentation/umlclass/UmlClassDiagramViewModel.java"));
        String multiLevelState = Files.readString(Path.of(
                "src/main/java/com/marcosmoreira/domainmodelstudio/presentation/umlclass/UmlClassMultiLevelState.java"));
        String center = Files.readString(Path.of(
                "src/main/java/com/marcosmoreira/domainmodelstudio/presentation/umlclass/UmlClassDiagramCenter.java"));
        String adapter = Files.readString(Path.of(
                "src/main/java/com/marcosmoreira/domainmodelstudio/presentation/umlclass/UmlClassCanvasAdapter.java"));
        String renderKit = Files.readString(Path.of(
                "src/main/java/com/marcosmoreira/domainmodelstudio/presentation/umlclass/UmlClassRenderKit.java"));

        assertTrue(viewModel.contains("UmlClassMultiLevelState"));
        assertTrue(multiLevelState.contains("UmlClassMultiLevelProjectionPolicy"));
        assertTrue(viewModel.contains("viewState().withCollapsedGroups"));
        assertTrue(viewModel.contains("updateSemanticZoomFactor"));
        assertTrue(center.contains("surface.onZoomFactorChanged"));
        assertTrue(adapter.contains("CanvasNodeDoubleClickPort"));
        assertTrue(adapter.contains("viewModel.projectedRelations()"));
        assertTrue(renderKit.contains("renderState.semanticLevel().showsMembers()"));
        assertTrue(renderKit.contains("uml-class-canvas-module-collapsed"));
    }
}
