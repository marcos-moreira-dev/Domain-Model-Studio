package com.marcosmoreira.domainmodelstudio.application.visual;

import static org.junit.jupiter.api.Assertions.assertEquals;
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

class Tanda051SemanticRootLayoutPrototypeTest {

    @Test
    void controllerStartsTraversalAndDiscoversServiceThenRepository() {
        UmlClassDiagramDocument document = document(
                List.of(
                        node("repo", "OrderRepository", UmlClassKind.REPOSITORY),
                        node("service", "OrderService", UmlClassKind.SERVICE),
                        node("controller", "OrderController", UmlClassKind.CONTROLLER)),
                List.of(
                        relation("r1", "controller", "service", UmlRelationKind.DEPENDENCY),
                        relation("r2", "service", "repo", UmlRelationKind.DEPENDENCY)));

        UmlClassSemanticLayoutPlan plan = new UmlClassSemanticLayoutPrototype().plan(document);

        assertEquals("controller", plan.rootClassIds().getFirst());
        assertEquals(List.of("controller", "service", "repo"), plan.traversalOrder());
        assertEquals(0, plan.semanticDepthByClassId().get("controller"));
        assertEquals(2, plan.semanticDepthByClassId().get("repo"));
    }

    @Test
    void structuralRootWorksWithoutFrameworkSpecificKinds() {
        UmlClassDiagramDocument document = document(
                List.of(
                        node("c", "Persistence", UmlClassKind.CLASS),
                        node("b", "UseCase", UmlClassKind.CLASS),
                        node("a", "HttpEntry", UmlClassKind.CLASS)),
                List.of(
                        relation("r1", "a", "b", UmlRelationKind.DEPENDENCY),
                        relation("r2", "b", "c", UmlRelationKind.DEPENDENCY)));

        UmlClassSemanticLayoutPlan plan = new UmlClassSemanticLayoutPrototype().plan(document);

        assertTrue(plan.rootClassIds().contains("a"));
        assertTrue(plan.traversalOrder().indexOf("a") < plan.traversalOrder().indexOf("b"));
        assertTrue(plan.traversalOrder().indexOf("b") < plan.traversalOrder().indexOf("c"));
    }

    @Test
    void classLayoutUsesSemanticTraversalAsStableTieBreaker() {
        UmlClassDiagramDocument document = document(
                List.of(
                        node("repo", "ZRepository", UmlClassKind.REPOSITORY),
                        node("service", "AService", UmlClassKind.SERVICE),
                        node("controller", "MController", UmlClassKind.CONTROLLER)),
                List.of(
                        relation("r1", "controller", "service", UmlRelationKind.DEPENDENCY),
                        relation("r2", "service", "repo", UmlRelationKind.DEPENDENCY)));

        List<VisualNodeReference> refs = new UmlClassLayoutPolicy().visualReferences(document, 0);

        assertTrue(order(refs, "uml-class:controller") < order(refs, "uml-class:service"));
        assertTrue(order(refs, "uml-class:service") < order(refs, "uml-class:repo"));
    }

    private static int order(List<VisualNodeReference> refs, String id) {
        return refs.stream().filter(ref -> ref.layoutId().value().equals(id)).findFirst().orElseThrow().orderIndex();
    }

    private static UmlClassDiagramDocument document(List<UmlClassNode> classes, List<UmlClassRelation> relations) {
        return new UmlClassDiagramDocument("Semantic roots", "prototype", LocalDate.of(2026, 7, 4),
                List.of(), classes, relations, "Tanda 051");
    }

    private static UmlClassNode node(String id, String name, UmlClassKind kind) {
        return new UmlClassNode(id, "", name, "com.acme", kind, UmlVisibility.PUBLIC,
                "", "", List.of(), "");
    }

    private static UmlClassRelation relation(String id, String source, String target, UmlRelationKind kind) {
        return new UmlClassRelation(id, source, target, kind, "", "", "");
    }
}
