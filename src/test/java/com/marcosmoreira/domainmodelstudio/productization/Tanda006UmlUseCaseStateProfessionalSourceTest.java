package com.marcosmoreira.domainmodelstudio.productization;

import static org.junit.jupiter.api.Assertions.assertTrue;

import java.nio.file.Files;
import java.nio.file.Path;
import org.junit.jupiter.api.Test;

class Tanda006UmlUseCaseStateProfessionalSourceTest {

    @Test
    void sourceKeepsUseCaseBoundaryAndStateNotationContracts() throws Exception {
        String parser = Files.readString(Path.of("src/main/java/com/marcosmoreira/domainmodelstudio/infrastructure/markdown/BehaviorMarkdownParser.java"));
        String exporter = Files.readString(Path.of("src/main/java/com/marcosmoreira/domainmodelstudio/infrastructure/markdown/BehaviorMarkdownExporter.java"));
        String svgWriter = Files.readString(Path.of("src/main/java/com/marcosmoreira/domainmodelstudio/infrastructure/svg/specialized/SpecializedSvgNodeWriter.java"));
        String validation = Files.readString(Path.of("src/main/java/com/marcosmoreira/domainmodelstudio/application/behavior/UmlBehaviorValidationPolicy.java"));

        assertTrue(parser.contains("ensureUseCaseSystemBoundaryIfNeeded"));
        assertTrue(exporter.contains("Límite del sistema"));
        assertTrue(exporter.contains("Estado inicial"));
        assertTrue(svgWriter.contains("renderSystemBoundary"));
        assertTrue(svgWriter.contains("renderInitialState"));
        assertTrue(validation.contains("contenedor visual"));
        assertTrue(validation.contains("transición saliente"));
    }
}
