package com.marcosmoreira.domainmodelstudio.application.behavior;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertThrows;

import com.marcosmoreira.domainmodelstudio.domain.behavior.BehaviorDiagramDocument;
import com.marcosmoreira.domainmodelstudio.domain.behavior.BehaviorDiagramKind;
import com.marcosmoreira.domainmodelstudio.domain.behavior.BehaviorEdgeKind;
import com.marcosmoreira.domainmodelstudio.domain.behavior.BehaviorNode;
import com.marcosmoreira.domainmodelstudio.domain.behavior.BehaviorNodeKind;
import org.junit.jupiter.api.Test;

class AddBehaviorEdgeEndpointPolicyTest {

    private final AddBehaviorEdgeUseCase useCase = new AddBehaviorEdgeUseCase();

    @Test
    void requiresExplicitEndpoints() {
        BehaviorDiagramDocument document = useCaseDocument();
        assertThrows(IllegalArgumentException.class,
                () -> useCase.add(document, "", "case", BehaviorEdgeKind.ASSOCIATION));
    }

    @Test
    void associationRequiresActorAndUseCase() {
        BehaviorDiagramDocument document = useCaseDocument()
                .withNode(node("case2", BehaviorNodeKind.USE_CASE));
        assertThrows(IllegalArgumentException.class,
                () -> useCase.add(document, "case", "case2", BehaviorEdgeKind.ASSOCIATION));
    }

    @Test
    void extendPreservesExtensionToBaseDirection() {
        BehaviorDiagramDocument document = useCaseDocument()
                .withNode(node("extension", BehaviorNodeKind.USE_CASE));
        BehaviorDiagramDocument updated = useCase.add(
                document, "extension", "case", BehaviorEdgeKind.EXTEND);
        assertEquals("extension", updated.edges().get(0).sourceNodeId());
        assertEquals("case", updated.edges().get(0).targetNodeId());
    }

    private static BehaviorDiagramDocument useCaseDocument() {
        return BehaviorDiagramDocument.blank("Casos", BehaviorDiagramKind.UML_USE_CASE)
                .withNode(node("actor", BehaviorNodeKind.ACTOR))
                .withNode(node("case", BehaviorNodeKind.USE_CASE));
    }

    private static BehaviorNode node(String id, BehaviorNodeKind kind) {
        return new BehaviorNode(id, kind, id, "", "", "", 0);
    }
}
