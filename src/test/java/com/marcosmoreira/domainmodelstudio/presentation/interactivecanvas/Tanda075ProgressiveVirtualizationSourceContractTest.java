package com.marcosmoreira.domainmodelstudio.presentation.interactivecanvas;

import static org.junit.jupiter.api.Assertions.assertAll;
import static org.junit.jupiter.api.Assertions.assertTrue;

import java.nio.file.Files;
import java.nio.file.Path;
import org.junit.jupiter.api.Test;

class Tanda075ProgressiveVirtualizationSourceContractTest {

    @Test
    void umlLargeCanvasShouldVirtualizeProgressivelyWithoutCouplingExportToLiveNodes() throws Exception {
        String coordinator = Files.readString(Path.of(
                "src/main/java/com/marcosmoreira/domainmodelstudio/presentation/interactivecanvas/InteractiveCanvasRenderCoordinator.java"));
        String surface = Files.readString(Path.of(
                "src/main/java/com/marcosmoreira/domainmodelstudio/presentation/diagramcanvas/ZoomableDiagramSurface.java"));
        String adapter = Files.readString(Path.of(
                "src/main/java/com/marcosmoreira/domainmodelstudio/presentation/umlclass/UmlClassCanvasAdapter.java"));
        String snapshotBuilder = Files.readString(Path.of(
                "src/main/java/com/marcosmoreira/domainmodelstudio/presentation/umlclass/UmlClassVisualExportSnapshotBuilder.java"));
        String roadmap = Files.readString(Path.of(
                "docs/tandas/TANDAS_072_076_ROADMAP_ROUTING_EXPORTACION_VIRTUALIZACION_QA.md"));

        assertAll(
                () -> assertTrue(coordinator.contains("CanvasViewportVirtualizationPlanner")),
                () -> assertTrue(coordinator.contains("refreshViewportOnly")),
                () -> assertTrue(coordinator.contains("AnimationTimer")),
                () -> assertTrue(coordinator.contains("CanvasMaterializedNodePool")),
                () -> assertTrue(coordinator.contains("CanvasProgressiveRenderQueue")),
                () -> assertTrue(coordinator.contains("nodeFingerprint")),
                () -> assertTrue(coordinator.contains("recordPulse")),
                () -> assertTrue(surface.contains("visibleWorkspaceBounds")),
                () -> assertTrue(surface.contains("onViewportChanged")),
                () -> assertTrue(adapter.contains("CanvasVirtualizationSettings.umlClassDefaults()")),
                () -> assertTrue(snapshotBuilder.contains("UmlClassVisualExportSnapshot")),
                () -> assertTrue(roadmap.contains("075 aplicada")),
                () -> assertTrue(roadmap.contains("virtualizar no equivale a filtrar"))
        );
    }
}
