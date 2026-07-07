package com.marcosmoreira.domainmodelstudio.presentation.umlclass;

import static org.junit.jupiter.api.Assertions.assertTrue;

import java.nio.charset.StandardCharsets;
import java.nio.file.Files;
import java.nio.file.Path;
import org.junit.jupiter.api.Test;

class Tanda062TransparencySourceContractTest {

    private static final Path UML = Path.of(
            "src/main/java/com/marcosmoreira/domainmodelstudio/presentation/umlclass");

    @Test
    void exposesCoverageAndMakesZoomAggregationExplicit() throws Exception {
        String viewModel = read("UmlClassDiagramViewModel.java");
        String center = read("UmlClassDiagramCenter.java");
        String structure = read("UmlClassStructurePanel.java");
        String renderKit = read("UmlClassRenderKit.java");

        assertTrue(viewModel.contains("viewOnlyFilterState"));
        assertTrue(viewModel.contains("viewCoveragePolicy.measure"));
        assertTrue(center.contains("uml-class-coverage-bar"));
        assertTrue(structure.contains("viewCoverageLabel"));
        assertTrue(renderKit.contains("resumen por zoom"));
        assertTrue(renderKit.contains("siguen presentes en el modelo"));
    }

    private static String read(String file) throws Exception {
        return Files.readString(UML.resolve(file), StandardCharsets.UTF_8);
    }
}
