package com.marcosmoreira.domainmodelstudio.application.visual;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertTrue;

import com.marcosmoreira.domainmodelstudio.domain.umlclass.UmlClassKind;
import com.marcosmoreira.domainmodelstudio.domain.umlclass.UmlClassNode;
import com.marcosmoreira.domainmodelstudio.domain.umlclass.UmlClassRelation;
import com.marcosmoreira.domainmodelstudio.domain.umlclass.UmlModuleGroup;
import com.marcosmoreira.domainmodelstudio.domain.umlclass.UmlRelationKind;
import com.marcosmoreira.domainmodelstudio.domain.umlclass.UmlVisibility;
import java.util.List;
import java.util.Set;
import org.junit.jupiter.api.Test;

class Tanda072RelationNoiseReductionTest {

    private final UmlClassMultiLevelProjectionPolicy policy = new UmlClassMultiLevelProjectionPolicy();

    @Test
    void overviewAggregatesWeakCrossModuleRelationsButKeepsMaterializedHierarchyTraceable() {
        List<UmlModuleGroup> modules = List.of(module("m1"), module("m2"));
        List<UmlClassNode> classes = List.of(node("a", "m1"), node("b", "m1"), node("c", "m2"));
        List<UmlClassRelation> relations = List.of(
                relation("d1", "a", "c", UmlRelationKind.DEPENDENCY),
                relation("d2", "b", "c", UmlRelationKind.DEPENDENCY),
                relation("h1", "a", "c", UmlRelationKind.INHERITANCE));

        UmlClassMultiLevelProjection overview = policy.project(
                modules,
                classes,
                relations,
                Set.of(),
                Set.of("m1", "m2"),
                UmlClassSemanticZoomLevel.OVERVIEW);

        assertEquals(3, overview.classes().size(), "las expansiones manuales materializan las clases");
        assertEquals(2, overview.relations().size());
        UmlClassProjectedRelation hierarchy = overview.relations().stream()
                .filter(relation -> relation.kind() == UmlRelationKind.INHERITANCE)
                .findFirst().orElseThrow();
        UmlClassProjectedRelation dependencies = overview.relations().stream()
                .filter(relation -> relation.kind() == UmlRelationKind.DEPENDENCY)
                .findFirst().orElseThrow();

        assertTrue(hierarchy.usesOriginalConnectorLayout(), "la herencia materializada no se resume");
        assertEquals(UmlClassProjectionEndpoint.module("m1"), dependencies.source());
        assertEquals(UmlClassProjectionEndpoint.module("m2"), dependencies.target());
        assertEquals(List.of("d1", "d2"), dependencies.sourceRelationIds());
        assertEquals(2, overview.summarizedRelationCount());
    }

    @Test
    void structureExpandsWeakRelationsBackToOriginalConnectors() {
        List<UmlModuleGroup> modules = List.of(module("m1"), module("m2"));
        List<UmlClassNode> classes = List.of(node("a", "m1"), node("b", "m1"), node("c", "m2"));
        List<UmlClassRelation> relations = List.of(
                relation("d1", "a", "c", UmlRelationKind.DEPENDENCY),
                relation("d2", "b", "c", UmlRelationKind.DEPENDENCY));

        UmlClassMultiLevelProjection structure = policy.project(
                modules, classes, relations, Set.of(), UmlClassSemanticZoomLevel.STRUCTURE);

        assertEquals(List.of("d1", "d2"), structure.relations().stream()
                .map(UmlClassProjectedRelation::id).sorted().toList());
        assertTrue(structure.relations().stream().allMatch(UmlClassProjectedRelation::usesOriginalConnectorLayout));
        assertEquals(0, structure.summarizedRelationCount());
    }

    private static UmlModuleGroup module(String id) {
        return new UmlModuleGroup(id, id, "com.acme." + id, "", "");
    }

    private static UmlClassNode node(String id, String moduleId) {
        return new UmlClassNode(id, moduleId, id, "com.acme", UmlClassKind.CLASS,
                UmlVisibility.PUBLIC, "", "", List.of(), "");
    }

    private static UmlClassRelation relation(String id, String source, String target, UmlRelationKind kind) {
        return new UmlClassRelation(id, source, target, kind, "", "", "");
    }
}
