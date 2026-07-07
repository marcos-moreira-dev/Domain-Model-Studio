package com.marcosmoreira.domainmodelstudio.application.visual;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertTrue;

import com.marcosmoreira.domainmodelstudio.domain.umlclass.UmlClassDiagramDocument;
import com.marcosmoreira.domainmodelstudio.domain.umlclass.UmlClassKind;
import com.marcosmoreira.domainmodelstudio.domain.umlclass.UmlClassNode;
import com.marcosmoreira.domainmodelstudio.domain.umlclass.UmlClassRelation;
import com.marcosmoreira.domainmodelstudio.domain.umlclass.UmlModuleGroup;
import com.marcosmoreira.domainmodelstudio.domain.umlclass.UmlRelationKind;
import com.marcosmoreira.domainmodelstudio.domain.umlclass.UmlVisibility;
import java.time.LocalDate;
import java.util.List;
import java.util.Map;
import org.junit.jupiter.api.Test;

class Tanda053HierarchicalLayoutPolicyTest {

    private final UmlClassHierarchicalLayoutPolicy policy = new UmlClassHierarchicalLayoutPolicy();

    @Test
    void condensedCycleOccupiesOneLevelAndDagSuccessorAdvances() {
        UmlClassDiagramDocument document = document(
                List.of(node("a", "A"), node("b", "B"), node("c", "C")),
                List.of(dep("ab", "a", "b"), dep("ba", "b", "a"), dep("bc", "b", "c")));

        UmlClassHierarchicalLayoutPlan plan = policy.plan(document);

        assertEquals(plan.levelByClassId().get("a"), plan.levelByClassId().get("b"));
        assertTrue(plan.levelByClassId().get("c") > plan.levelByClassId().get("b"));
        assertEquals(2, plan.layers().size());
    }

    @Test
    void barycenterSweepsReduceCrossingsWithoutBreakingTopologicalLevels() {
        UmlClassDiagramDocument document = document(
                List.of(node("a", "A"), node("b", "B"), node("c", "C"), node("d", "D")),
                List.of(
                        dep("ac", "a", "c"),
                        dep("ad", "a", "d"),
                        dep("bc", "b", "c")));

        UmlClassHierarchicalLayoutPlan plan = policy.plan(document);

        assertTrue(plan.crossingsBeforeMinimization() > plan.crossingsAfterMinimization(),
                "El barrido debe conservar el mejor orden y reducir al menos un cruce del caso controlado.");
        assertEquals(0L, plan.crossingsAfterMinimization());
        assertEquals(0, plan.levelByClassId().get("a"));
        assertEquals(0, plan.levelByClassId().get("b"));
        assertEquals(1, plan.levelByClassId().get("c"));
        assertEquals(1, plan.levelByClassId().get("d"));
    }

    @Test
    void actualUmlGeneratorPlacesDependencyChainOnSuccessiveVerticalLevels() {
        UmlModuleGroup module = new UmlModuleGroup("backend", "Backend", "com.acme", "", "");
        UmlClassDiagramDocument document = new UmlClassDiagramDocument(
                "Jerarquia", "borrador", LocalDate.of(2026, 7, 5),
                List.of(module),
                List.of(
                        node("controller", "PedidoController", module.id(), UmlClassKind.CONTROLLER),
                        node("service", "PedidoService", module.id(), UmlClassKind.SERVICE),
                        node("repo", "PedidoRepository", module.id(), UmlClassKind.REPOSITORY)),
                List.of(dep("cs", "controller", "service"), dep("sr", "service", "repo")),
                "");

        List<VisualNodeReference> references = new UmlClassLayoutPolicy().visualReferences(document, 0);
        Map<com.marcosmoreira.domainmodelstudio.domain.diagram.DiagramElementId,
                com.marcosmoreira.domainmodelstudio.domain.layout.DiagramPoint> positions =
                new DefaultVisualLayoutGenerator().positionsFor(references);

        VisualNodeReference controller = reference(references, "uml-class:controller");
        VisualNodeReference service = reference(references, "uml-class:service");
        VisualNodeReference repo = reference(references, "uml-class:repo");
        assertEquals(0, controller.hierarchyLevel());
        assertEquals(1, service.hierarchyLevel());
        assertEquals(2, repo.hierarchyLevel());
        assertTrue(positions.get(controller.layoutId()).y() < positions.get(service.layoutId()).y());
        assertTrue(positions.get(service.layoutId()).y() < positions.get(repo.layoutId()).y());
    }

    @Test
    void planIsDeterministicWhenInputOrderChanges() {
        List<UmlClassNode> forward = List.of(node("a", "A"), node("b", "B"), node("c", "C"), node("d", "D"));
        List<UmlClassRelation> relations = List.of(
                dep("ac", "a", "c"), dep("ad", "a", "d"), dep("bc", "b", "c"));
        UmlClassHierarchicalLayoutPlan first = policy.plan(document(forward, relations));
        UmlClassHierarchicalLayoutPlan second = policy.plan(document(
                List.of(forward.get(3), forward.get(1), forward.get(0), forward.get(2)),
                List.of(relations.get(2), relations.get(0), relations.get(1))));

        assertEquals(first.layers(), second.layers());
        assertEquals(first.orderedClassIds(), second.orderedClassIds());
        assertEquals(first.crossingsAfterMinimization(), second.crossingsAfterMinimization());
    }

    private static UmlClassDiagramDocument document(List<UmlClassNode> nodes, List<UmlClassRelation> relations) {
        return new UmlClassDiagramDocument(
                "T053", "borrador", LocalDate.of(2026, 7, 5), List.of(), nodes, relations, "");
    }

    private static UmlClassNode node(String id, String name) {
        return node(id, name, "", UmlClassKind.CLASS);
    }

    private static UmlClassNode node(String id, String name, String moduleId, UmlClassKind kind) {
        return new UmlClassNode(id, moduleId, name, "com.acme", kind,
                UmlVisibility.PUBLIC, "", "", List.of(), "");
    }

    private static UmlClassRelation dep(String id, String source, String target) {
        return new UmlClassRelation(id, source, target, UmlRelationKind.DEPENDENCY, "", "", "");
    }

    private static VisualNodeReference reference(List<VisualNodeReference> references, String id) {
        return references.stream().filter(reference -> reference.layoutId().value().equals(id)).findFirst().orElseThrow();
    }
}
