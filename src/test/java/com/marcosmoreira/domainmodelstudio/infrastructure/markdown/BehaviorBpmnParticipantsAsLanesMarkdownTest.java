package com.marcosmoreira.domainmodelstudio.infrastructure.markdown;

import static org.junit.jupiter.api.Assertions.assertEquals;

import com.marcosmoreira.domainmodelstudio.domain.behavior.BehaviorNodeKind;
import org.junit.jupiter.api.Test;

class BehaviorBpmnParticipantsAsLanesMarkdownTest {

    @Test
    void participantsSectionBecomesLanes() throws Exception {
        String markdown = """
                ---
                diagram_type: "bpmn-basic"
                name: "Atencion de orden"
                ---
                # Participantes

                - Cliente
                - Vendedor

                # Flujo

                - Inicio
                - Registrar orden
                - Fin
                """;

        var project = new BehaviorMarkdownParser().parse(markdown, "inline.md");
        var document = project.behaviorDiagram().orElseThrow();

        long lanes = document.nodes().stream().filter(node -> node.kind() == BehaviorNodeKind.LANE).count();
        assertEquals(2, lanes, "La sección Participantes debe producir carriles (LANE).");
    }
}
