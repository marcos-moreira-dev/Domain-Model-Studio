package com.marcosmoreira.domainmodelstudio.infrastructure.markdown;

import static org.junit.jupiter.api.Assertions.assertAll;
import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertTrue;

import com.marcosmoreira.domainmodelstudio.domain.behavior.BehaviorNodeKind;
import com.marcosmoreira.domainmodelstudio.domain.behavior.SequenceCombinedFragmentSpec;
import com.marcosmoreira.domainmodelstudio.domain.behavior.SequenceFragmentKind;
import org.junit.jupiter.api.Test;

class BehaviorSequenceAlternativeSectionImportTest {

    @Test
    void alternativeBulletsAreImportedAsOneAltFragmentWithOperandsNotAsFakeParticipants() throws Exception {
        String markdown = """
                ---
                diagram_type: "uml-sequence"
                name: "Autenticación"
                ---
                # Participantes

                - Usuario
                - Cliente JavaFX
                - API de identidad

                # Mensajes

                1. Usuario -> Cliente JavaFX: abre shell autorizado
                2. Cliente JavaFX -> API de identidad: devuelve token crudo una sola vez

                # Alternativas

                - Si el usuario no existe, está inactivo o la contraseña falla.
                - Si la sesión no puede persistirse.
                """;

        var project = new BehaviorMarkdownParser().parse(markdown, "inline.md");
        var document = project.behaviorDiagram().orElseThrow();
        var fragments = document.nodes().stream()
                .filter(node -> node.kind() == BehaviorNodeKind.FRAGMENT)
                .toList();
        SequenceCombinedFragmentSpec spec = SequenceCombinedFragmentSpec.fromNode(fragments.getFirst());

        assertAll(
                () -> assertEquals(3, document.nodes().stream()
                        .filter(node -> node.kind() == BehaviorNodeKind.PARTICIPANT)
                        .count()),
                () -> assertEquals(1, fragments.size()),
                () -> assertEquals(SequenceFragmentKind.ALT, spec.kind()),
                () -> assertEquals("Alternativas", spec.title()),
                () -> assertEquals(1, spec.startMessageIndex()),
                () -> assertEquals(2, spec.endMessageIndex()),
                () -> assertEquals(2, spec.operands().size()),
                () -> assertTrue(spec.operands().stream().anyMatch(operand -> operand.guard().contains("usuario no existe"))),
                () -> assertTrue(spec.operands().stream().allMatch(operand -> operand.startMessageIndex() == 1 && operand.endMessageIndex() == 2))
        );
    }

    @Test
    void exceptionSectionIsTreatedAsSequenceAlternativeBeforeGenericNotes() throws Exception {
        String markdown = """
                ---
                diagram_type: "uml-sequence"
                name: "Confirmar venta"
                ---
                # Participantes

                - Cajero
                - API de ventas

                # Mensajes

                1. Cajero -> API de ventas: confirmar venta

                # Excepciones

                - Si falta stock.
                """;

        var project = new BehaviorMarkdownParser().parse(markdown, "inline.md");
        var document = project.behaviorDiagram().orElseThrow();
        var fragments = document.nodes().stream()
                .filter(node -> node.kind() == BehaviorNodeKind.FRAGMENT)
                .toList();
        SequenceCombinedFragmentSpec spec = SequenceCombinedFragmentSpec.fromNode(fragments.getFirst());

        assertAll(
                () -> assertEquals(1, fragments.size()),
                () -> assertEquals(SequenceFragmentKind.OPT, spec.kind()),
                () -> assertEquals("Si falta stock", spec.guard()),
                () -> assertEquals(1, spec.operands().size())
        );
    }
}
