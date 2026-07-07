package com.marcosmoreira.domainmodelstudio.infrastructure.markdown;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertTrue;

import com.marcosmoreira.domainmodelstudio.domain.architecture.ArchitectureDiagramKind;
import com.marcosmoreira.domainmodelstudio.domain.catalog.DiagramTypeId;
import com.marcosmoreira.domainmodelstudio.domain.diagram.DiagramProject;
import java.nio.file.Path;
import org.junit.jupiter.api.Test;

class ArchitectureMarkdownParserExporterTest {

    @Test
    void shouldImportOfficialC4ContextExample() throws Exception {
        DiagramProject project = new ArchitectureMarkdownParser()
                .parse(Path.of("examples", "markdown", "diagramas", "c4_context_sistema_administrativo_minimo.md"));

        assertEquals(DiagramTypeId.C4_CONTEXT, project.metadata().diagramTypeId());
        assertTrue(project.architectureDiagram().isPresent());
        assertEquals(ArchitectureDiagramKind.C4_CONTEXT, project.architectureDiagram().orElseThrow().diagramKind());
        assertEquals(6, project.architectureDiagram().orElseThrow().nodes().size());
        assertEquals(4, project.architectureDiagram().orElseThrow().edges().size());
    }

    @Test
    void shouldImportOfficialC4ContainersExample() throws Exception {
        DiagramProject project = new ArchitectureMarkdownParser()
                .parse(Path.of("examples", "markdown", "diagramas", "c4_containers_sistema_administrativo_minimo.md"));

        assertEquals(DiagramTypeId.C4_CONTAINERS, project.metadata().diagramTypeId());
        assertTrue(project.architectureDiagram().isPresent());
        assertEquals(ArchitectureDiagramKind.C4_CONTAINERS, project.architectureDiagram().orElseThrow().diagramKind());
        assertEquals(3, project.architectureDiagram().orElseThrow().nodes().size());
        assertEquals(2, project.architectureDiagram().orElseThrow().edges().size());
        assertTrue(project.architectureDiagram().orElseThrow().notes().contains("Docker Compose"));
    }

    @Test
    void shouldImportOfficialTechnicalDeploymentExample() throws Exception {
        DiagramProject project = new ArchitectureMarkdownParser()
                .parse(Path.of("examples", "markdown", "diagramas", "technical_deployment_piloto_minimo.md"));

        assertEquals(DiagramTypeId.TECHNICAL_DEPLOYMENT, project.metadata().diagramTypeId());
        assertTrue(project.architectureDiagram().isPresent());
        assertEquals(ArchitectureDiagramKind.TECHNICAL_DEPLOYMENT, project.architectureDiagram().orElseThrow().diagramKind());
        assertEquals(7, project.architectureDiagram().orElseThrow().nodes().size());
        assertEquals(5, project.architectureDiagram().orElseThrow().edges().size());
        assertTrue(project.architectureDiagram().orElseThrow().notes().contains("credenciales"));
    }

    @Test
    void shouldExportImportableArchitectureMarkdown() throws Exception {
        DiagramProject project = new ArchitectureMarkdownParser()
                .parse(Path.of("examples", "markdown", "diagramas", "c4_containers_sistema_administrativo_minimo.md"));

        String markdown = new ArchitectureMarkdownExporter().export(project);

        assertTrue(markdown.contains("diagram_type: \"c4-containers\""));
        assertTrue(markdown.contains("# Contenedores"));
        assertTrue(markdown.contains("# Relaciones"));
    }

    @Test
    void shouldImportProfessionalTechnicalDeploymentSections() throws Exception {
        DiagramProject project = new ArchitectureMarkdownParser()
                .parse(Path.of("examples", "markdown", "diagramas", "technical_deployment_uens_gordito.md"));

        var document = project.architectureDiagram().orElseThrow();

        assertEquals(14, document.nodes().size());
        assertEquals(11, document.edges().size());
        assertTrue(document.nodes().stream().anyMatch(node -> node.displayName().equals("API backend Spring Boot")));
        assertTrue(document.nodes().stream().anyMatch(node -> node.displayName().equals("Base PostgreSQL escolar")));
        assertTrue(document.notes().contains("credenciales"));
    }

    @Test
    void shouldExportTechnicalDeploymentByProfessionalSections() throws Exception {
        DiagramProject project = new ArchitectureMarkdownParser()
                .parse(Path.of("examples", "markdown", "diagramas", "technical_deployment_piloto_minimo.md"));

        String markdown = new ArchitectureMarkdownExporter().export(project);

        assertTrue(markdown.contains("# Clientes y estaciones"));
        assertTrue(markdown.contains("# Servidores y nodos"));
        assertTrue(markdown.contains("# Servicios y procesos"));
        assertTrue(markdown.contains("# Bases de datos"));
        assertTrue(markdown.contains("# Redes"));
    }

    @Test
    void shouldKeepC4ScopeNotesOutOfFakeContainerNodes() throws Exception {
        DiagramProject project = new ArchitectureMarkdownParser()
                .parse(Path.of("examples", "markdown", "diagramas", "c4_containers_uens_gordito.md"));

        assertEquals(5, project.architectureDiagram().orElseThrow().nodes().size());
        assertEquals(6, project.architectureDiagram().orElseThrow().edges().size());
        assertTrue(project.architectureDiagram().orElseThrow().notes().contains("JWT"));
        assertTrue(project.architectureDiagram().orElseThrow().nodes().stream()
                .noneMatch(node -> node.displayName().contains("Seguridad JWT")));
        assertTrue(project.architectureDiagram().orElseThrow().nodes().stream()
                .noneMatch(node -> node.displayName().contains("Los roles implementados")));
    }
}
