package com.marcosmoreira.domainmodelstudio.infrastructure.markdown;

import static org.junit.jupiter.api.Assertions.assertAll;
import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertTrue;

import com.marcosmoreira.domainmodelstudio.domain.behavior.BehaviorNodeKind;
import org.junit.jupiter.api.Test;

class BehaviorUseCaseStateProfessionalMarkdownTest {

    @Test
    void useCaseImportAddsSystemBoundaryWhenMarkdownOnlyListsActorsAndCases() throws Exception {
        String markdown = """
                ---
                diagram_type: "uml-use-case"
                name: "Ventas"
                ---
                # Actores

                - Cajero

                # Casos de uso

                - Registrar venta

                # Relaciones

                - Cajero -> Registrar venta
                """;

        var project = new BehaviorMarkdownParser().parse(markdown, "inline.md");
        var document = project.behaviorDiagram().orElseThrow();

        assertAll(
                () -> assertEquals(1, document.nodes().stream().filter(node -> node.kind() == BehaviorNodeKind.SYSTEM_BOUNDARY).count()),
                () -> assertEquals(1, document.nodes().stream().filter(node -> node.kind() == BehaviorNodeKind.ACTOR).count()),
                () -> assertEquals(1, document.nodes().stream().filter(node -> node.kind() == BehaviorNodeKind.USE_CASE).count())
        );
    }

    @Test
    void behaviorMarkdownExporterSeparatesUseCaseAndStateProfessionalSections() throws Exception {
        String markdown = """
                ---
                diagram_type: "uml-state"
                name: "Compra"
                ---
                # Estado inicial

                - estado inicial: Inicio

                # Estados

                - estado: DRAFT
                - estado: CONFIRMED

                # Estados finales

                - estado final: Cerrada

                # Transiciones

                - Inicio -> DRAFT: crear
                - DRAFT -> CONFIRMED: confirmar [válida] / aplicar inventario
                - CONFIRMED -> Cerrada: cerrar
                """;

        var project = new BehaviorMarkdownParser().parse(markdown, "inline.md");
        String exported = new BehaviorMarkdownExporter().export(project);

        assertAll(
                () -> assertTrue(exported.contains("# Estado inicial")),
                () -> assertTrue(exported.contains("# Estados finales")),
                () -> assertTrue(exported.contains("# Transiciones")),
                () -> assertTrue(exported.contains("confirmar [válida] / aplicar inventario"))
        );
    }
}
