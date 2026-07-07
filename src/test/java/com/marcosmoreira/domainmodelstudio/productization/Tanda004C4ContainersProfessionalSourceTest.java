package com.marcosmoreira.domainmodelstudio.productization;

import static org.junit.jupiter.api.Assertions.assertFalse;
import static org.junit.jupiter.api.Assertions.assertTrue;

import java.io.IOException;
import java.nio.charset.StandardCharsets;
import java.nio.file.Files;
import java.nio.file.Path;
import org.junit.jupiter.api.Test;

/** Candados de fuente para que los ejemplos oficiales no vuelvan a mezclar C4 con despliegue o detalles internos. */
class Tanda004C4ContainersProfessionalSourceTest {

    @Test
    void officialMinimalC4ContainersShouldNotModelDockerOrEmbeddedPdfAsContainers() throws IOException {
        String markdown = Files.readString(Path.of("examples", "markdown", "diagramas", "c4_containers_sistema_administrativo_minimo.md"), StandardCharsets.UTF_8);
        String containersSection = section(markdown, "# Contenedores", "# Relaciones");

        assertFalse(containersSection.contains("Docker"), "Docker/Compose debe documentarse en despliegue técnico, no como contenedor C4.");
        assertFalse(containersSection.contains("Generador de reportes"), "Si reportes/PDF viven en backend, no son contenedor C4 separado.");
        assertTrue(markdown.contains("Docker Compose"), "La regla debe quedar como nota para guiar a la IA/usuario.");
    }

    @Test
    void officialUensC4ContainersShouldNotUseJwtAsContainer() throws IOException {
        String markdown = Files.readString(Path.of("examples", "markdown", "diagramas", "c4_containers_uens_gordito.md"), StandardCharsets.UTF_8);
        String containersSection = section(markdown, "# Contenedores", "# Relaciones");

        assertFalse(containersSection.contains("Seguridad JWT"), "JWT es mecanismo interno mientras no exista proveedor desplegable separado.");
        assertTrue(markdown.contains("JWT y validación de tokens quedan como responsabilidad interna de la API"));
    }

    @Test
    void c4ContainersGrammarShouldStateDockerIsNotAC4Container() throws IOException {
        String grammar = Files.readString(Path.of("src", "main", "resources", "ai-resources", "04_c4_contexto_contenedores_gramatica.md"), StandardCharsets.UTF_8);

        assertTrue(grammar.contains("contenedor\" no significa Docker"));
        assertTrue(grammar.contains("generadores PDF embebidos"));
        assertTrue(grammar.contains("Despliegue técnico"));
    }

    private static String section(String markdown, String start, String end) {
        int startIndex = markdown.indexOf(start);
        int endIndex = markdown.indexOf(end, startIndex + start.length());
        if (startIndex < 0 || endIndex < 0) {
            throw new AssertionError("No se encontró la sección " + start + " hasta " + end);
        }
        return markdown.substring(startIndex, endIndex);
    }
}
