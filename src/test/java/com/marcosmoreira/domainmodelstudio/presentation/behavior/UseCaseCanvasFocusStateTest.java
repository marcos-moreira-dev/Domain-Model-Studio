package com.marcosmoreira.domainmodelstudio.presentation.behavior;

import static org.junit.jupiter.api.Assertions.assertEquals;
import com.marcosmoreira.domainmodelstudio.domain.behavior.*;
import java.time.LocalDate;
import java.util.List;
import org.junit.jupiter.api.Test;

class UseCaseCanvasFocusStateTest {
    @Test
    void dimsOnlyElementsOutsideTheSelectedUseCaseNeighborhood() {
        BehaviorNode actor = new BehaviorNode("actor", BehaviorNodeKind.ACTOR, "Actor", "", "", "", 0);
        BehaviorNode useCase = new BehaviorNode("uc", BehaviorNodeKind.USE_CASE, "Caso", "", "", "", 1);
        BehaviorNode outside = new BehaviorNode("outside", BehaviorNodeKind.USE_CASE, "Otro", "", "", "", 2);
        BehaviorEdge related = new BehaviorEdge("related", "actor", "uc", BehaviorEdgeKind.ASSOCIATION, "", "", "");
        BehaviorDiagramDocument document = new BehaviorDiagramDocument("demo", "borrador", LocalDate.now(),
                BehaviorDiagramKind.UML_USE_CASE, List.of(actor, useCase, outside), List.of(related), "");
        UseCaseCanvasFocusState state = new UseCaseCanvasFocusState();

        state.update(true, document, "uc");

        assertEquals(1.0, state.nodeOpacity("actor"));
        assertEquals(0.22, state.nodeOpacity("outside"));
        assertEquals(1.0, state.edgeOpacity("related"));
    }
}
