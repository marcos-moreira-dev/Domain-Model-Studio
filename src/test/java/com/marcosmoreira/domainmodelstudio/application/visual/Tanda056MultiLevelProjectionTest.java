package com.marcosmoreira.domainmodelstudio.application.visual;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertFalse;
import static org.junit.jupiter.api.Assertions.assertTrue;

import com.marcosmoreira.domainmodelstudio.domain.umlclass.UmlClassKind;
import com.marcosmoreira.domainmodelstudio.domain.umlclass.UmlClassNode;
import com.marcosmoreira.domainmodelstudio.domain.umlclass.UmlClassRelation;
import com.marcosmoreira.domainmodelstudio.domain.umlclass.UmlModuleGroup;
import com.marcosmoreira.domainmodelstudio.domain.umlclass.UmlRelationKind;
import com.marcosmoreira.domainmodelstudio.domain.umlclass.UmlVisibility;
import java.util.ArrayList;
import java.util.Collections;
import java.util.List;
import java.util.Set;
import org.junit.jupiter.api.Test;

class Tanda056MultiLevelProjectionTest {

    private final UmlClassMultiLevelProjectionPolicy policy = new UmlClassMultiLevelProjectionPolicy();

    @Test
    void collapsedModuleHidesItsClassesDropsInternalEdgesAndAggregatesOutgoingEdges() {
        List<UmlModuleGroup> modules = List.of(module("m1"), module("m2"));
        List<UmlClassNode> classes = List.of(node("a", "m1"), node("b", "m1"), node("c", "m2"));
        List<UmlClassRelation> relations = List.of(
                relation("internal", "a", "b"),
                relation("ac", "a", "c"),
                relation("bc", "b", "c"));

        UmlClassMultiLevelProjection projection = policy.project(
                modules, classes, relations, Set.of("m1"), UmlClassSemanticZoomLevel.DETAIL);

        assertEquals(List.of("c"), projection.classes().stream().map(UmlClassNode::id).toList());
        assertEquals(Set.of("m1"), projection.effectiveCollapsedModuleIds());
        assertEquals(1, projection.relations().size());
        UmlClassProjectedRelation projected = projection.relations().get(0);
        assertEquals(UmlClassProjectionEndpoint.module("m1"), projected.source());
        assertEquals(UmlClassProjectionEndpoint.umlClass("c"), projected.target());
        assertEquals(List.of("ac", "bc"), projected.sourceRelationIds());
        assertTrue(projected.aggregated());
        assertFalse(projected.usesOriginalConnectorLayout());
    }

    @Test
    void detailWithoutCollapsePreservesOriginalClassesAndConnectorIdentity() {
        List<UmlClassNode> classes = List.of(node("a", "m1"), node("c", "m2"));
        UmlClassMultiLevelProjection projection = policy.project(
                List.of(module("m1"), module("m2")),
                classes,
                List.of(relation("ac", "a", "c")),
                Set.of(),
                UmlClassSemanticZoomLevel.DETAIL);

        assertEquals(classes, projection.classes());
        assertEquals(1, projection.relations().size());
        assertEquals("ac", projection.relations().get(0).id());
        assertTrue(projection.relations().get(0).usesOriginalConnectorLayout());
    }

    @Test
    void overviewAutomaticallyCollapsesVisibleModulesAndIsDeterministic() {
        List<UmlModuleGroup> modules = List.of(module("m1"), module("m2"));
        List<UmlClassNode> classes = List.of(node("a", "m1"), node("b", "m1"), node("c", "m2"));
        List<UmlClassRelation> relations = List.of(relation("ac", "a", "c"), relation("bc", "b", "c"));

        UmlClassMultiLevelProjection first = policy.project(
                modules, classes, relations, Set.of(), UmlClassSemanticZoomLevel.OVERVIEW);

        ArrayList<UmlModuleGroup> reversedModules = new ArrayList<>(modules);
        ArrayList<UmlClassNode> reversedClasses = new ArrayList<>(classes);
        ArrayList<UmlClassRelation> reversedRelations = new ArrayList<>(relations);
        Collections.reverse(reversedModules);
        Collections.reverse(reversedClasses);
        Collections.reverse(reversedRelations);
        UmlClassMultiLevelProjection second = policy.project(
                reversedModules, reversedClasses, reversedRelations, Set.of(), UmlClassSemanticZoomLevel.OVERVIEW);

        assertTrue(first.classes().isEmpty());
        assertEquals(Set.of("m1", "m2"), first.effectiveCollapsedModuleIds());
        assertEquals(first.relations(), second.relations());
        assertEquals(1, first.relations().size());
        assertEquals(UmlClassProjectionEndpoint.module("m1"), first.relations().get(0).source());
        assertEquals(UmlClassProjectionEndpoint.module("m2"), first.relations().get(0).target());
    }

    private static UmlModuleGroup module(String id) {
        return new UmlModuleGroup(id, id, "com.acme." + id, "", "");
    }

    private static UmlClassNode node(String id, String moduleId) {
        return new UmlClassNode(id, moduleId, id, "com.acme", UmlClassKind.CLASS,
                UmlVisibility.PUBLIC, "", "", List.of(), "");
    }

    private static UmlClassRelation relation(String id, String source, String target) {
        return new UmlClassRelation(id, source, target, UmlRelationKind.DEPENDENCY, "", "", "");
    }
}
