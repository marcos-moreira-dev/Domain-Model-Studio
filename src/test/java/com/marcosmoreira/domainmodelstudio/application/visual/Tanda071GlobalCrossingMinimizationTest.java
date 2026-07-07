package com.marcosmoreira.domainmodelstudio.application.visual;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertTrue;

import com.marcosmoreira.domainmodelstudio.domain.umlclass.UmlClassRelation;
import com.marcosmoreira.domainmodelstudio.domain.umlclass.UmlRelationKind;
import java.util.List;
import org.junit.jupiter.api.Test;

class Tanda071GlobalCrossingMinimizationTest {

    @Test
    void crossedTwoLayerGraphIsReorderedWithoutChangingLayerMembership() {
        List<List<String>> layers = List.of(
                List.of("a", "b"),
                List.of("x", "y"));
        List<UmlClassRelation> relations = List.of(
                relation("r1", "a", "y", UmlRelationKind.ASSOCIATION),
                relation("r2", "b", "x", UmlRelationKind.ASSOCIATION));

        UmlClassCrossingOptimizationPlan plan = new UmlClassGlobalCrossingMinimizationPolicy()
                .optimize(layers, relations);

        assertEquals(1L, plan.crossingsBefore());
        assertEquals(0L, plan.crossingsAfter());
        assertTrue(plan.weightedCostAfter() < plan.weightedCostBefore());
        assertEquals(List.of("a", "b"), plan.layers().get(0));
        assertEquals(List.of("y", "x"), plan.layers().get(1));
    }

    @Test
    void optimizerNeverReturnsAPlanWorseThanItsInput() {
        List<List<String>> layers = List.of(
                List.of("a", "b", "c"),
                List.of("x", "y", "z"),
                List.of("p", "q"));
        List<UmlClassRelation> relations = List.of(
                relation("r1", "a", "z", UmlRelationKind.INHERITANCE),
                relation("r2", "b", "y", UmlRelationKind.DEPENDENCY),
                relation("r3", "c", "x", UmlRelationKind.COMPOSITION),
                relation("r4", "x", "q", UmlRelationKind.ASSOCIATION),
                relation("r5", "z", "p", UmlRelationKind.IMPLEMENTATION));

        UmlClassCrossingOptimizationPlan plan = new UmlClassGlobalCrossingMinimizationPolicy()
                .optimize(layers, relations);

        assertTrue(plan.weightedCostAfter() <= plan.weightedCostBefore());
        assertTrue(plan.crossingsAfter() <= plan.crossingsBefore()
                || plan.weightedCostAfter() < plan.weightedCostBefore());
        assertEquals(8, plan.layers().stream().mapToInt(List::size).sum());
    }

    private static UmlClassRelation relation(
            String id,
            String source,
            String target,
            UmlRelationKind kind
    ) {
        return new UmlClassRelation(id, source, target, kind, "", "", "");
    }
}
