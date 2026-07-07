package com.marcosmoreira.domainmodelstudio.infrastructure.svg.specialized;

import static org.junit.jupiter.api.Assertions.assertTrue;

import com.marcosmoreira.domainmodelstudio.domain.catalog.DiagramTypeId;
import com.marcosmoreira.domainmodelstudio.domain.diagram.DiagramProject;
import com.marcosmoreira.domainmodelstudio.domain.modulemap.ModuleDependency;
import com.marcosmoreira.domainmodelstudio.domain.modulemap.ModuleMapDocument;
import com.marcosmoreira.domainmodelstudio.domain.modulemap.ModuleNode;
import java.time.LocalDate;
import java.util.List;
import org.junit.jupiter.api.Test;

class SpecializedModuleMapSvgLegendTest {

    @Test
    void moduleMapSvgIncludesProfessionalLegendBeforeNodes() {
        ModuleMapDocument document = new ModuleMapDocument(
                "Sistema", "borrador", LocalDate.now(),
                List.of(ModuleNode.root("ventas", "Ventas"), ModuleNode.root("inventario", "Inventario")),
                List.of(ModuleDependency.of("dep", "ventas", "inventario")), "");
        DiagramProject project = DiagramProject.blank("mapa", "Mapa", DiagramTypeId.ADMIN_MODULE_MAP)
                .withModuleMap(document);

        String svg = new SpecializedVisualSvgDiagramExporter().export(project);

        assertTrue(svg.contains("module-map-legend"));
        assertTrue(svg.contains("A → B significa"));
        assertTrue(svg.indexOf("module-map-legend") < svg.indexOf("id=\"nodes\""));
    }
}
