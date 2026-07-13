package com.marcosmoreira.domainmodelstudio.application.behavior;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertTrue;

import com.marcosmoreira.domainmodelstudio.domain.behavior.*;
import java.time.LocalDate;
import java.util.List;
import org.junit.jupiter.api.Test;

class UseCaseNeighborhoodQueryTest {

    @Test
    void returnsActorsUsedUseCasesAndOnlyDirectRelations() {
        BehaviorNode actor = node("actor", BehaviorNodeKind.ACTOR);
        BehaviorNode selected = node("uc-login", BehaviorNodeKind.USE_CASE);
        BehaviorNode included = node("uc-audit", BehaviorNodeKind.USE_CASE);
        BehaviorNode unrelated = node("uc-other", BehaviorNodeKind.USE_CASE);
        BehaviorEdge association = edge("a", actor.id(), selected.id(), BehaviorEdgeKind.ASSOCIATION);
        BehaviorEdge include = edge("i", selected.id(), included.id(), BehaviorEdgeKind.INCLUDE);
        BehaviorEdge outside = edge("o", unrelated.id(), included.id(), BehaviorEdgeKind.EXTEND);
        BehaviorDiagramDocument document = new BehaviorDiagramDocument("demo", "borrador", LocalDate.now(),
                BehaviorDiagramKind.UML_USE_CASE, List.of(actor, selected, included, unrelated),
                List.of(association, include, outside), "");

        UseCaseNeighborhoodQuery.Neighborhood result = new UseCaseNeighborhoodQuery().find(document, selected.id());

        assertEquals(3, result.nodeIds().size());
        assertEquals(2, result.edgeIds().size());
        assertTrue(result.nodeIds().containsAll(List.of(actor.id(), selected.id(), included.id())));
    }

    private static BehaviorNode node(String id, BehaviorNodeKind kind) {
        return new BehaviorNode(id, kind, id, "", "", "", 0);
    }

    private static BehaviorEdge edge(String id, String source, String target, BehaviorEdgeKind kind) {
        return new BehaviorEdge(id, source, target, kind, "", "", "");
    }
}
