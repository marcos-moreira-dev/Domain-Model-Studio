package com.marcosmoreira.domainmodelstudio.application.modulemap;

import static org.junit.jupiter.api.Assertions.assertTrue;

import com.marcosmoreira.domainmodelstudio.domain.modulemap.DependencyKind;
import com.marcosmoreira.domainmodelstudio.domain.modulemap.ModuleDependency;
import com.marcosmoreira.domainmodelstudio.domain.modulemap.ModuleKind;
import com.marcosmoreira.domainmodelstudio.domain.modulemap.ModuleMapDocument;
import com.marcosmoreira.domainmodelstudio.domain.modulemap.ModuleNode;
import com.marcosmoreira.domainmodelstudio.domain.modulemap.ModuleStatus;
import java.time.LocalDate;
import java.util.List;
import org.junit.jupiter.api.Test;

class ModuleMapProfessionalSemanticsTest {

    private final ValidateModuleMapUseCase validator = new ValidateModuleMapUseCase();

    @Test
    void warnsWhenDirectionLegendIsMissing() {
        ModuleMapDocument document = new ModuleMapDocument(
                "Sistema administrativo", "borrador", LocalDate.now(),
                List.of(root("ventas", "Ventas"), root("inventario", "Inventario")),
                List.of(new ModuleDependency("dep", "ventas", "inventario", DependencyKind.USES,
                        "Ventas consulta stock", "")), "");

        ModuleMapValidationResult result = validator.validate(document);

        assertTrue(result.warnings().stream().anyMatch(message -> message.contains("leyenda de dirección")));
    }

    @Test
    void warnsAboutCyclesAndParentChildDependency() {
        ModuleNode ventas = root("ventas", "Ventas");
        ModuleNode borrador = new ModuleNode("ventas_borrador", "Borrador", "ventas",
                ModuleKind.SUPPORT, ModuleStatus.PLANNED, "Gestiona borradores", "", List.of(), "");
        ModuleMapDocument document = new ModuleMapDocument(
                "Sistema administrativo", "borrador", LocalDate.now(),
                List.of(ventas, borrador, root("inventario", "Inventario")),
                List.of(
                        new ModuleDependency("dep_padre", "ventas", "ventas_borrador", DependencyKind.USES,
                                "duplicado de contención", ""),
                        new ModuleDependency("dep_a", "ventas", "inventario", DependencyKind.USES,
                                "consulta stock", ""),
                        new ModuleDependency("dep_b", "inventario", "ventas", DependencyKind.USES,
                                "notifica stock", "")),
                ModuleMapProfessionalSemantics.DEPENDENCY_DIRECTION_LEGEND);

        ModuleMapValidationResult result = validator.validate(document);

        assertTrue(result.warnings().stream().anyMatch(message -> message.contains("padre-hijo")));
        assertTrue(result.warnings().stream().anyMatch(message -> message.contains("cíclica")));
    }

    private static ModuleNode root(String id, String name) {
        return new ModuleNode(id, name, "", ModuleKind.MAIN, ModuleStatus.PLANNED,
                "Responsabilidad de " + name, "", List.of(), "");
    }
}
