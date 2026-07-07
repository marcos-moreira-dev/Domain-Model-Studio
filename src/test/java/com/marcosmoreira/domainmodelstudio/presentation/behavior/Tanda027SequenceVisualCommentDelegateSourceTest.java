package com.marcosmoreira.domainmodelstudio.presentation.behavior;

import static org.junit.jupiter.api.Assertions.assertTrue;

import java.nio.file.Files;
import java.nio.file.Path;
import org.junit.jupiter.api.Test;

class Tanda027SequenceVisualCommentDelegateSourceTest {

    @Test
    void sequenceRenderKitUnwrapsVisualCommentAdapter() throws Exception {
        String source = Files.readString(Path.of("src/main/java/com/marcosmoreira/domainmodelstudio/presentation/behavior/SequenceRenderKit.java"));
        assertTrue(source.contains("VisualCommentCanvasAdapter"));
        assertTrue(source.contains("visualCommentAdapter.delegate()"));
        assertTrue(source.contains("sequenceAdapter.messageY(connector.id())"));
        assertTrue(source.contains("sequenceAdapter.messageLabel(connector.id(), connector.label())"));
    }

    @Test
    void visualCommentAdapterDelegatesConnectorMove() throws Exception {
        String source = Files.readString(Path.of("src/main/java/com/marcosmoreira/domainmodelstudio/presentation/interactivecanvas/VisualCommentCanvasAdapter.java"));
        assertTrue(source.contains("CanvasConnectorMovePort"));
        assertTrue(source.contains("public InteractiveCanvasAdapter delegate()"));
        assertTrue(source.contains("supportsConnectorMove(String connectorId)"));
        assertTrue(source.contains("moveConnectorBy(String connectorId, double deltaX, double deltaY)"));
    }
}
