package com.marcosmoreira.domainmodelstudio.presentation.umlclass;

import static org.junit.jupiter.api.Assertions.assertTrue;

import java.io.IOException;
import java.nio.charset.StandardCharsets;
import java.nio.file.Files;
import java.nio.file.Path;
import org.junit.jupiter.api.Test;

class UmlClassVisualCostSourceTest {

    private static final Path UML_CLASS_PACKAGE = Path.of(
            "src/main/java/com/marcosmoreira/domainmodelstudio/presentation/umlclass"
    );

    @Test
    void viewModelMustEstimateVisibleCostBeforePublishingListsToCanvas() throws IOException {
        String viewModel = Files.readString(UML_CLASS_PACKAGE.resolve("UmlClassDiagramViewModel.java"), StandardCharsets.UTF_8);
        String coordinator = Files.readString(UML_CLASS_PACKAGE.resolve("UmlClassDiagramLayoutCoordinator.java"), StandardCharsets.UTF_8);
        int estimate = coordinator.indexOf("activeVisualCostEstimate.set(visualCostEstimator.estimate");
        int prepare = coordinator.indexOf("prepareVisibleLayout(safeFiltered)");

        assertTrue(coordinator.contains("private final UmlClassVisualCostEstimator visualCostEstimator"),
                "La coordinación de layout debe conservar un estimador dedicado para la vista UML activa.");
        assertTrue(viewModel.contains("activeVisualCostEstimateProperty")
                        && coordinator.contains("activeVisualCostEstimateProperty"),
                "El costo visual debe seguir expuesto por el ViewModel a través del coordinador.");
        assertTrue(estimate >= 0, "Debe calcularse un costo visual para la vista filtrada.");
        assertTrue(prepare >= 0 && estimate < prepare,
                "La estimación debe ocurrir antes de preparar/publicar la vista que dispara render del canvas.");
    }

    @Test
    void structurePanelMustExposeVisualCostToTheUser() throws IOException {
        String source = Files.readString(UML_CLASS_PACKAGE.resolve("UmlClassStructurePanel.java"), StandardCharsets.UTF_8);

        assertTrue(source.contains("visualCostLabel"),
                "El panel izquierdo debe mostrar el costo visual de la vista activa.");
        assertTrue(source.contains("activeVisualCostEstimateProperty().addListener"),
                "El panel debe reaccionar cuando cambia el costo visual por vista/filtro.");
        assertTrue(source.contains("Costo visual:"),
                "La etiqueta debe usar lenguaje de producto, no jerga interna de backend/código.");
    }
}
