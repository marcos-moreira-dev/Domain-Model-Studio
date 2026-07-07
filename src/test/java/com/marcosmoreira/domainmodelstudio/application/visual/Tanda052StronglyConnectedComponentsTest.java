package com.marcosmoreira.domainmodelstudio.application.visual;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertFalse;
import static org.junit.jupiter.api.Assertions.assertTrue;

import com.marcosmoreira.domainmodelstudio.domain.umlclass.UmlClassDiagramDocument;
import com.marcosmoreira.domainmodelstudio.domain.umlclass.UmlClassKind;
import com.marcosmoreira.domainmodelstudio.domain.umlclass.UmlClassNode;
import com.marcosmoreira.domainmodelstudio.domain.umlclass.UmlClassRelation;
import com.marcosmoreira.domainmodelstudio.domain.umlclass.UmlRelationKind;
import com.marcosmoreira.domainmodelstudio.domain.umlclass.UmlVisibility;
import java.time.LocalDate;
import java.util.List;
import org.junit.jupiter.api.Test;

class Tanda052StronglyConnectedComponentsTest {

    @Test
    void threeNodeCycleCollapsesIntoOneCyclicComponentAndDagContinues() {
        UmlClassDiagramDocument document = document(
                List.of(node("a", "A"), node("b", "B"), node("c", "C"), node("d", "D")),
                List.of(
                        relation("r1", "a", "b"),
                        relation("r2", "b", "c"),
                        relation("r3", "c", "a"),
                        relation("r4", "c", "d")));

        UmlClassSemanticCondensationPlan plan = new UmlClassSemanticGraphAnalyzer().analyze(document);
        String cycleId = plan.componentIdByClassId().get("a");
        String dId = plan.componentIdByClassId().get("d");

        assertEquals(cycleId, plan.componentIdByClassId().get("b"));
        assertEquals(cycleId, plan.componentIdByClassId().get("c"));
        assertTrue(plan.cyclicComponentIds().contains(cycleId));
        assertTrue(plan.edges().contains(new UmlClassSemanticComponentEdge(cycleId, dId)));
        assertTrue(plan.topologicalComponentOrder().indexOf(cycleId) < plan.topologicalComponentOrder().indexOf(dId));
    }

    @Test
    void selfLoopIsCyclicButNeverLeaksAsCondensationSelfEdge() {
        UmlClassDiagramDocument document = document(
                List.of(node("a", "A"), node("b", "B")),
                List.of(relation("self", "a", "a"), relation("next", "a", "b")));

        UmlClassSemanticCondensationPlan plan = new UmlClassSemanticGraphAnalyzer().analyze(document);
        String aId = plan.componentIdByClassId().get("a");

        assertTrue(plan.cyclicComponentIds().contains(aId));
        assertFalse(plan.edges().stream().anyMatch(edge -> edge.sourceComponentId().equals(edge.targetComponentId())));
    }

    @Test
    void analysisIsDeterministicAcrossInputPermutations() {
        List<UmlClassRelation> relations = List.of(
                relation("r1", "a", "b"), relation("r2", "b", "a"), relation("r3", "b", "c"));
        UmlClassSemanticGraphAnalyzer analyzer = new UmlClassSemanticGraphAnalyzer();

        UmlClassSemanticCondensationPlan first = analyzer.analyze(document(
                List.of(node("c", "C"), node("a", "A"), node("b", "B")), relations));
        UmlClassSemanticCondensationPlan second = analyzer.analyze(document(
                List.of(node("b", "B"), node("c", "C"), node("a", "A")), List.of(relations.get(2), relations.get(0), relations.get(1))));

        assertEquals(first.components(), second.components());
        assertEquals(first.edges(), second.edges());
        assertEquals(first.topologicalComponentOrder(), second.topologicalComponentOrder());
    }

    private static UmlClassDiagramDocument document(List<UmlClassNode> nodes, List<UmlClassRelation> relations) {
        return new UmlClassDiagramDocument("SCC", "Tanda 052", LocalDate.of(2026, 7, 5),
                List.of(), nodes, relations, "SCC + DAG");
    }

    private static UmlClassNode node(String id, String name) {
        return new UmlClassNode(id, "", name, "com.acme", UmlClassKind.CLASS, UmlVisibility.PUBLIC,
                "", "", List.of(), "");
    }

    private static UmlClassRelation relation(String id, String source, String target) {
        return new UmlClassRelation(id, source, target, UmlRelationKind.DEPENDENCY, "", "", "");
    }
}
