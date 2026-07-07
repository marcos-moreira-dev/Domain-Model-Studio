package com.marcosmoreira.domainmodelstudio.productization;

import static org.junit.jupiter.api.Assertions.assertTrue;

import java.nio.file.Files;
import java.nio.file.Path;
import org.junit.jupiter.api.Test;

/** Candados fuente de la Tanda 007: mapa de módulos y modelo conceptual profesional. */
class Tanda007ModuleMapConceptualProfessionalSourceTest {

    @Test
    void moduleMapProfessionalSemanticsExistsAndIsWiredToValidator() throws Exception {
        String semantics = Files.readString(Path.of("src/main/java/com/marcosmoreira/domainmodelstudio/application/modulemap/ModuleMapProfessionalSemantics.java"));
        String validator = Files.readString(Path.of("src/main/java/com/marcosmoreira/domainmodelstudio/application/modulemap/ValidateModuleMapUseCase.java"));

        assertTrue(semantics.contains("DEPENDENCY_DIRECTION_LEGEND"));
        assertTrue(semantics.contains("Dependencia cíclica"));
        assertTrue(validator.contains("professionalSemantics.warnings"));
    }

    @Test
    void conceptualProfessionalSemanticsExistsAndIsWiredToDomainValidator() throws Exception {
        String semantics = Files.readString(Path.of("src/main/java/com/marcosmoreira/domainmodelstudio/domain/validation/ConceptualModelProfessionalSemantics.java"));
        String validator = Files.readString(Path.of("src/main/java/com/marcosmoreira/domainmodelstudio/domain/validation/DiagramModelValidator.java"));
        String codes = Files.readString(Path.of("src/main/java/com/marcosmoreira/domainmodelstudio/domain/validation/ValidationCode.java"));

        assertTrue(semantics.contains("CONCEPTUAL_INVENTORY_MOVEMENT_WITHOUT_SOURCE_RELATION"));
        assertTrue(semantics.contains("CONCEPTUAL_WEAK_ENTITY_WITHOUT_PARTIAL_KEY"));
        assertTrue(validator.contains("professionalSemantics.validate"));
        assertTrue(codes.contains("CONCEPTUAL_CONFIGURATION_ISOLATED"));
    }

    @Test
    void moduleMapMarkdownAndSvgExposeLegend() throws Exception {
        String exporter = Files.readString(Path.of("src/main/java/com/marcosmoreira/domainmodelstudio/infrastructure/markdown/ModuleMapMarkdownExporter.java"));
        String svg = Files.readString(Path.of("src/main/java/com/marcosmoreira/domainmodelstudio/infrastructure/svg/specialized/SpecializedVisualSvgWriter.java"));

        assertTrue(exporter.contains("# Leyenda"));
        assertTrue(svg.contains("module-map-legend"));
        assertTrue(svg.contains("A → B significa"));
    }
}
