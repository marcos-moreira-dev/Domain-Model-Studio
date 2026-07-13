package com.marcosmoreira.domainmodelstudio.presentation.interactivecanvas;

import static org.junit.jupiter.api.Assertions.assertTrue;

import java.nio.charset.StandardCharsets;
import java.nio.file.Files;
import java.nio.file.Path;
import org.junit.jupiter.api.Test;

/** Evita volver a introducir una reconstrucción completa por cada nodo arrastrado. */
class CanvasAtomicMultiNodeMoveSourceTest {

    @Test
    void logicalGraphSelectionShouldCommitWithOneLayoutMutation() throws Exception {
        String adapter = read("presentation/logicalbusinessgraph/LogicalBusinessGraphCanvasAdapter.java");
        String viewModel = read("presentation/logicalbusinessgraph/LogicalBusinessGraphViewModel.java");
        String support = read("presentation/interactivecanvas/CanvasAtomicNodeMoveSupport.java");
        assertTrue(adapter.contains("viewModel.moveNodesBy(layoutIds, deltaX, deltaY)"));
        assertTrue(viewModel.contains("CanvasAtomicNodeMoveSupport.move"));
        assertTrue(support.contains("layoutService.moveNodesBy(project, ids, deltaX, deltaY)"));
    }

    @Test
    void behaviorDiagramsShouldBatchUnlessUseCaseContainmentIsRequired() throws Exception {
        String adapter = read("presentation/behavior/BehaviorCanvasAdapter.java");
        assertTrue(adapter.contains("import com.marcosmoreira.domainmodelstudio.domain.behavior.BehaviorDiagramKind;"));
        assertTrue(adapter.contains("viewModel.currentKind() != BehaviorDiagramKind.UML_USE_CASE"));
        assertTrue(adapter.contains("viewModel.moveNodesBy(layoutIds, deltaX, deltaY)"));
    }

    private static String read(String relative) throws Exception {
        return Files.readString(Path.of("src/main/java/com/marcosmoreira/domainmodelstudio").resolve(relative),
                StandardCharsets.UTF_8);
    }
}
