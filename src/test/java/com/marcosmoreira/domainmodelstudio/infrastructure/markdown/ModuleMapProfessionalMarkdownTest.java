package com.marcosmoreira.domainmodelstudio.infrastructure.markdown;

import static org.junit.jupiter.api.Assertions.assertTrue;

import com.marcosmoreira.domainmodelstudio.domain.catalog.DiagramTypeId;
import com.marcosmoreira.domainmodelstudio.domain.diagram.DiagramProject;
import com.marcosmoreira.domainmodelstudio.domain.modulemap.ModuleDependency;
import com.marcosmoreira.domainmodelstudio.domain.modulemap.ModuleMapDocument;
import com.marcosmoreira.domainmodelstudio.domain.modulemap.ModuleNode;
import java.time.LocalDate;
import java.util.List;
import org.junit.jupiter.api.Test;

class ModuleMapProfessionalMarkdownTest {

    @Test
    void exporterIncludesDirectionLegendAndParserKeepsItAsNotes() throws Exception {
        ModuleMapDocument document = new ModuleMapDocument(
                "Mi tienda", "borrador", LocalDate.now(),
                List.of(ModuleNode.root("ventas", "Ventas"), ModuleNode.root("inventario", "Inventario")),
                List.of(ModuleDependency.of("dep", "ventas", "inventario")), "");
        DiagramProject project = DiagramProject.blank("mapa", "Mapa", DiagramTypeId.ADMIN_MODULE_MAP)
                .withModuleMap(document);

        String markdown = new ModuleMapMarkdownExporter().export(project);
        DiagramProject imported = new ModuleMapMarkdownParser().parse(markdown, "mapa.md");

        assertTrue(markdown.contains("# Leyenda"));
        assertTrue(markdown.contains("A -> B significa"));
        assertTrue(imported.moduleMap().orElseThrow().notes().contains("A -> B significa"));
    }
}
