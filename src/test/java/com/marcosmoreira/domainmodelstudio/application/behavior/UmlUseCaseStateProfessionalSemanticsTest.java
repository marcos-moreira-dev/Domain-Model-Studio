package com.marcosmoreira.domainmodelstudio.application.behavior;

import static org.junit.jupiter.api.Assertions.assertTrue;

import com.marcosmoreira.domainmodelstudio.domain.behavior.BehaviorDiagramDocument;
import com.marcosmoreira.domainmodelstudio.domain.behavior.BehaviorDiagramKind;
import com.marcosmoreira.domainmodelstudio.domain.behavior.BehaviorEdge;
import com.marcosmoreira.domainmodelstudio.domain.behavior.BehaviorEdgeKind;
import com.marcosmoreira.domainmodelstudio.domain.behavior.BehaviorNode;
import com.marcosmoreira.domainmodelstudio.domain.behavior.BehaviorNodeKind;
import java.time.LocalDate;
import java.util.List;
import org.junit.jupiter.api.Test;

class UmlUseCaseStateProfessionalSemanticsTest {

    private final ValidateBehaviorDiagramUseCase validate = new ValidateBehaviorDiagramUseCase();

    @Test
    void useCaseBoundaryIsVisualContainerAndShouldNotReceiveConnectors() {
        BehaviorNode actor = node("actor", BehaviorNodeKind.ACTOR, "Administrador");
        BehaviorNode boundary = node("sistema", BehaviorNodeKind.SYSTEM_BOUNDARY, "Sistema administrativo");
        BehaviorNode caseNode = node("caso", BehaviorNodeKind.USE_CASE, "Registrar venta");
        BehaviorDiagramDocument document = document(BehaviorDiagramKind.UML_USE_CASE, List.of(actor, boundary, caseNode), List.of(
                edge("e1", actor.id(), boundary.id(), BehaviorEdgeKind.ASSOCIATION, ""),
                edge("e2", actor.id(), caseNode.id(), BehaviorEdgeKind.ASSOCIATION, "")
        ));

        BehaviorDiagramValidationResult result = validate.validate(document);

        assertTrue(result.warnings().stream().anyMatch(warning -> warning.contains("límite del sistema") && warning.contains("contenedor visual")));
    }

    @Test
    void stateInitialAndFinalRequireReachableLifecycleEdges() {
        BehaviorNode initial = node("inicio", BehaviorNodeKind.INITIAL_STATE, "Inicio");
        BehaviorNode finalState = node("fin", BehaviorNodeKind.FINAL_STATE, "Cerrado");
        BehaviorDiagramDocument document = document(BehaviorDiagramKind.UML_STATE, List.of(initial, finalState), List.of());

        BehaviorDiagramValidationResult result = validate.validate(document);

        assertTrue(result.warnings().stream().anyMatch(warning -> warning.contains("estado inicial") && warning.contains("transición saliente")));
        assertTrue(result.warnings().stream().anyMatch(warning -> warning.contains("estado final") && warning.contains("alcanzable")));
    }

    private static BehaviorDiagramDocument document(BehaviorDiagramKind kind, List<BehaviorNode> nodes, List<BehaviorEdge> edges) {
        return new BehaviorDiagramDocument("UML", "borrador", LocalDate.of(2026, 5, 1), kind, nodes, edges, "");
    }

    private static BehaviorNode node(String id, BehaviorNodeKind kind, String name) {
        return new BehaviorNode(id, kind, name, "", "", "", 0);
    }

    private static BehaviorEdge edge(String id, String source, String target, BehaviorEdgeKind kind, String label) {
        return new BehaviorEdge(id, source, target, kind, label, "", "");
    }
}
