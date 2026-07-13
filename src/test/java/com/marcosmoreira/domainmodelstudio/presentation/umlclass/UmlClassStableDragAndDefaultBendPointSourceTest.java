package com.marcosmoreira.domainmodelstudio.presentation.umlclass;

import static org.junit.jupiter.api.Assertions.assertTrue;

import java.nio.file.Files;
import java.nio.file.Path;
import org.junit.jupiter.api.Test;

class UmlClassStableDragAndDefaultBendPointSourceTest {
    @Test
    void umlDragCommitsOnlyOnReleaseSoContainersCannotMoveTheCoordinateSystemMidGesture() throws Exception {
        String source = Files.readString(Path.of(
                "src/main/java/com/marcosmoreira/domainmodelstudio/presentation/interactivecanvas/CanvasInteractionCapabilityResolver.java"));

        assertTrue(source.contains("CommitMode commit = CommitMode.ON_RELEASE"));
    }

    @Test
    void projectedDefaultRoutesAreMaterializedBeforeAnyPointEdit() throws Exception {
        String source = Files.readString(Path.of(
                "src/main/java/com/marcosmoreira/domainmodelstudio/presentation/umlclass/UmlClassBendPointBatchEditor.java"));

        assertTrue(source.contains("layout.withConnectorId(id)"));
        assertTrue(source.contains("materializeForEdit(connectorId);"));
        assertTrue(source.contains("grouped.keySet().forEach(this::materializeForEdit)"));
    }
}
