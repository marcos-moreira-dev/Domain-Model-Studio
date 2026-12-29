package com.marcosmoreira.domainmodelstudio.application.visual;

import static org.junit.jupiter.api.Assertions.assertTrue;

import com.marcosmoreira.domainmodelstudio.domain.behavior.BehaviorDiagramDocument;
import com.marcosmoreira.domainmodelstudio.domain.behavior.BehaviorDiagramKind;
import com.marcosmoreira.domainmodelstudio.domain.behavior.BehaviorNode;
import com.marcosmoreira.domainmodelstudio.domain.behavior.BehaviorNodeKind;
import java.time.LocalDate;
import java.util.ArrayList;
import java.util.List;
import org.junit.jupiter.api.Test;

class UmlUseCaseAutoLayoutPolicyTextFitTest {

    @Test
    void useCaseOvalGrowsWithTextLength() {
        BehaviorNode shortUseCase = node("u1", "Pagar");
        BehaviorNode longUseCase = node("u2", "CU-OPT-ACC-01 · Iniciar sesión y consultar la identidad/autoridad vigente");
        BehaviorDiagramDocument document = new BehaviorDiagramDocument(
                "Casos", "borrador", LocalDate.now(), BehaviorDiagramKind.UML_USE_CASE,
                List.of(shortUseCase, longUseCase), List.of(), "");

        List<VisualNodeReference> references = new UmlUseCaseAutoLayoutPolicy().visualReferences(document);

        VisualNodeReference shortRef = reference(references, "u1");
        VisualNodeReference longRef = reference(references, "u2");
        assertTrue(longRef.preferredWidth() > shortRef.preferredWidth(),
                "El óvalo con texto largo debe ser más ancho que el corto.");
    }

    @Test
    void systemBoundaryGrowsWithUseCaseCount() {
        BehaviorNode boundary = new BehaviorNode("b1", BehaviorNodeKind.SYSTEM_BOUNDARY, "Sistema", "", "", "", 0);
        BehaviorDiagramDocument small = document(boundary, List.of(node("u1", "Pagar")));
        BehaviorDiagramDocument large = document(boundary, List.of(
                node("u1", "Pagar"), node("u2", "Cobrar"), node("u3", "Abonar"), node("u4", "Devolver"),
                node("u5", "Cotizar"), node("u6", "Revisar"), node("u7", "Facturar"), node("u8", "Inventariar"),
                node("u9", "Reportar")));

        VisualNodeReference smallBoundary = reference(new UmlUseCaseAutoLayoutPolicy().visualReferences(small), "b1");
        VisualNodeReference largeBoundary = reference(new UmlUseCaseAutoLayoutPolicy().visualReferences(large), "b1");

        assertTrue(largeBoundary.preferredWidth() > smallBoundary.preferredWidth(),
                "La frontera debe crecer con más casos de uso.");
    }

    private static BehaviorDiagramDocument document(BehaviorNode boundary, List<BehaviorNode> useCases) {
        List<BehaviorNode> nodes = new ArrayList<>(useCases);
        nodes.add(boundary);
        return new BehaviorDiagramDocument("Casos", "borrador", LocalDate.now(), BehaviorDiagramKind.UML_USE_CASE, nodes, List.of(), "");
    }

    private static VisualNodeReference reference(List<VisualNodeReference> references, String id) {
        return references.stream()
                .filter(ref -> ref.layoutId().equals(VisualElementLayoutIds.behaviorNode(id)))
                .findFirst().orElseThrow();
    }

    private static BehaviorNode node(String id, String name) {
        return new BehaviorNode(id, BehaviorNodeKind.USE_CASE, name, "", "", "", 0);
    }
}
