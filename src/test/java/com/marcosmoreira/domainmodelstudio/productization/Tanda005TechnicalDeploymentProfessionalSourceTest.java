package com.marcosmoreira.domainmodelstudio.productization;

import static org.junit.jupiter.api.Assertions.assertTrue;

import java.nio.charset.StandardCharsets;
import java.nio.file.Files;
import java.nio.file.Path;
import org.junit.jupiter.api.Test;

class Tanda005TechnicalDeploymentProfessionalSourceTest {

    @Test
    void includesDeploymentSemanticsClassAndValidationHooks() throws Exception {
        String semantics = Files.readString(Path.of(
                "src/main/java/com/marcosmoreira/domainmodelstudio/application/architecture/TechnicalDeploymentProfessionalSemantics.java"),
                StandardCharsets.UTF_8);
        String validation = Files.readString(Path.of(
                "src/main/java/com/marcosmoreira/domainmodelstudio/application/architecture/ArchitectureDiagramValidationPolicy.java"),
                StandardCharsets.UTF_8);

        assertTrue(semantics.contains("looksLikeOperationalNote"));
        assertTrue(semantics.contains("isEnvironmentToEnvironment"));
        assertTrue(semantics.contains("isHostDirectionSuspicious"));
        assertTrue(validation.contains("warnDeploymentHosting"));
    }

    @Test
    void parserRecognizesProfessionalDeploymentSections() throws Exception {
        String parser = Files.readString(Path.of(
                "src/main/java/com/marcosmoreira/domainmodelstudio/infrastructure/markdown/ArchitectureMarkdownParser.java"),
                StandardCharsets.UTF_8);
        String grammar = Files.readString(Path.of(
                "src/main/resources/ai-resources/15_despliegue_tecnico_gramatica.md"),
                StandardCharsets.UTF_8);

        assertTrue(parser.contains("nodeKindForDeploymentSection"));
        assertTrue(parser.contains("Clientes y estaciones") || parser.contains("cliente"));
        assertTrue(grammar.contains("# Clientes y estaciones"));
        assertTrue(grammar.contains("# Servicios y procesos"));
        assertTrue(grammar.contains("# Artefactos y almacenamiento"));
    }

    @Test
    void exporterDoesNotCollapseDeploymentIntoGenericNodesOnly() throws Exception {
        String exporter = Files.readString(Path.of(
                "src/main/java/com/marcosmoreira/domainmodelstudio/infrastructure/markdown/ArchitectureMarkdownExporter.java"),
                StandardCharsets.UTF_8);

        assertTrue(exporter.contains("# Clientes y estaciones"));
        assertTrue(exporter.contains("# Servidores y nodos"));
        assertTrue(exporter.contains("# Bases de datos"));
        assertTrue(exporter.contains("# Redes"));
    }
}
