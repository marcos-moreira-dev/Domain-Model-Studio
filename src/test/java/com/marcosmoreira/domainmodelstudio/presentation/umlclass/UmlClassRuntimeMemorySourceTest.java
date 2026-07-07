package com.marcosmoreira.domainmodelstudio.presentation.umlclass;

import static org.junit.jupiter.api.Assertions.assertTrue;

import java.io.IOException;
import java.nio.charset.StandardCharsets;
import java.nio.file.Files;
import java.nio.file.Path;
import org.junit.jupiter.api.Test;

class UmlClassRuntimeMemorySourceTest {

    private static final Path UML_CLASS_PACKAGE = Path.of(
            "src/main/java/com/marcosmoreira/domainmodelstudio/presentation/umlclass"
    );

    @Test
    void viewModelMustRefreshRuntimeMemoryBeforePublishingCanvasLists() throws IOException {
        String viewModel = Files.readString(UML_CLASS_PACKAGE.resolve("UmlClassDiagramViewModel.java"), StandardCharsets.UTF_8);
        String coordinator = Files.readString(UML_CLASS_PACKAGE.resolve("UmlClassDiagramLayoutCoordinator.java"), StandardCharsets.UTF_8);
        int memory = coordinator.indexOf("activeRuntimeMemorySnapshot.set(runtimeMemoryMonitor.snapshot())");
        int prepare = coordinator.indexOf("prepareVisibleLayout(safeFiltered)");

        assertTrue(coordinator.contains("private final UmlClassRuntimeMemoryMonitor runtimeMemoryMonitor"),
                "La coordinación de layout debe conservar un monitor dedicado de memoria/JVM.");
        assertTrue(viewModel.contains("activeRuntimeMemorySnapshotProperty")
                        && coordinator.contains("activeRuntimeMemorySnapshotProperty"),
                "El estado de memoria debe exponerse como propiedad observable para la UI.");
        assertTrue(memory >= 0, "Debe tomarse una lectura de memoria para la vista UML activa.");
        assertTrue(prepare >= 0 && memory < prepare,
                "La memoria debe leerse antes de preparar/publicar la vista que dispara render del canvas.");
    }

    @Test
    void structurePanelMustExposeRuntimeMemoryToTheUser() throws IOException {
        String source = Files.readString(UML_CLASS_PACKAGE.resolve("UmlClassStructurePanel.java"), StandardCharsets.UTF_8);

        assertTrue(source.contains("runtimeMemoryLabel"),
                "El panel izquierdo debe mostrar la presión de memoria/JVM.");
        assertTrue(source.contains("activeRuntimeMemorySnapshotProperty().addListener"),
                "El panel debe reaccionar cuando cambia la lectura de memoria.");
        assertTrue(source.contains("Memoria:"),
                "La etiqueta debe usar lenguaje visible de producto.");
    }
}
