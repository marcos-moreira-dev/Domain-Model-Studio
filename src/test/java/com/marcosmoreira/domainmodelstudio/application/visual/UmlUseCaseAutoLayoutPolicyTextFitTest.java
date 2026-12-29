package com.marcosmoreira.domainmodelstudio.application.visual;

import static org.junit.jupiter.api.Assertions.assertTrue;

import com.marcosmoreira.domainmodelstudio.domain.behavior.BehaviorDiagramDocument;
import com.marcosmoreira.domainmodelstudio.domain.behavior.BehaviorDiagramKind;
import com.marcosmoreira.domainmodelstudio.domain.behavior.BehaviorNode;
import com.marcosmoreira.domainmodelstudio.domain.behavior.BehaviorNodeKind;
import java.time.LocalDate;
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

    private static VisualNodeReference reference(List<VisualNodeReference> references, String id) {
        return references.stream()
                .filter(ref -> ref.layoutId().equals(VisualElementLayoutIds.behaviorNode(id)))
                .findFirst().orElseThrow();
    }

    private static BehaviorNode node(String id, String name) {
        return new BehaviorNode(id, BehaviorNodeKind.USE_CASE, name, "", "", "", 0);
    }
}
