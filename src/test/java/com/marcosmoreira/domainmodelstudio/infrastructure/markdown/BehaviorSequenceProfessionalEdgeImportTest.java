package com.marcosmoreira.domainmodelstudio.infrastructure.markdown;

import static org.junit.jupiter.api.Assertions.assertAll;
import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertTrue;

import com.marcosmoreira.domainmodelstudio.domain.behavior.BehaviorEdgeKind;
import org.junit.jupiter.api.Test;

class BehaviorSequenceProfessionalEdgeImportTest {

    @Test
    void reverseArrowImportsReturnMessageFromRightToLeftParticipant() throws Exception {
        String markdown = """
                ---
                diagram_type: "uml-sequence"
                name: "Respuesta DB"
                ---
                # Participantes

                - API de identidad
                - Base de datos PostgreSQL

                # Mensajes

                1. API de identidad -> Base de datos PostgreSQL: consulta usuario
                2. API de identidad <- Base de datos PostgreSQL: usuario encontrado
                """;

        var project = new BehaviorMarkdownParser().parse(markdown, "inline.md");
        var document = project.behaviorDiagram().orElseThrow();
        var second = document.edges().get(1);

        assertAll(
                () -> assertEquals("base_de_datos_postgresql", second.sourceNodeId()),
                () -> assertEquals("api_de_identidad", second.targetNodeId()),
                () -> assertEquals(BehaviorEdgeKind.RETURN_MESSAGE, second.kind()),
                () -> assertEquals("usuario encontrado", second.label())
        );
    }

    @Test
    void participantOnlySequenceDoesNotInventTemporalMessages() throws Exception {
        String markdown = """
                ---
                diagram_type: "uml-sequence"
                name: "Participantes sin mensajes"
                ---
                # Participantes

                - Usuario
                - API
                - Base de datos
                """;

        var project = new BehaviorMarkdownParser().parse(markdown, "inline.md");
        var document = project.behaviorDiagram().orElseThrow();

        assertAll(
                () -> assertEquals(3, document.nodes().size()),
                () -> assertTrue(document.edges().isEmpty())
        );
    }
}
