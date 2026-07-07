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
import java.util.List;
import java.util.Set;
import org.junit.jupiter.api.Test;

class Tanda068StableSemanticZoomTopologyTest {

    @Test
    void overviewKeepsModuleTopologyAndManualExpansionOverridesOnlyAutoCollapse() {
        List<UmlModuleGroup> modules = List.of(
                module("root", "catalog"),
                module("api", "catalog/api"),
                module("sales", "sales"));
        List<UmlClassNode> classes = List.of(node("controller", "api"), node("service", "sales"));
        UmlClassMultiLevelProjection projection = new UmlClassMultiLevelProjectionPolicy().project(
                modules, classes, List.of(relation("r", "controller", "service")),
                Set.of(), Set.of("api"), UmlClassSemanticZoomLevel.OVERVIEW);

        assertEquals(List.of("root", "api", "sales"), projection.modules().stream().map(UmlModuleGroup::id).toList());
        assertEquals(List.of("controller"), projection.classes().stream().map(UmlClassNode::id).toList());
        assertFalse(projection.effectiveCollapsedModuleIds().contains("api"));
        assertTrue(projection.effectiveCollapsedModuleIds().contains("sales"));
        assertEquals(UmlClassProjectionEndpoint.umlClass("controller"), projection.relations().get(0).source());
        assertEquals(UmlClassProjectionEndpoint.module("sales"), projection.relations().get(0).target());
    }

    @Test
    void topologyPolicyRetainsOnlyAncestorsOfVisibleBranches() {
        List<UmlModuleGroup> modules = List.of(
                module("catalog", "catalog"),
                module("api", "catalog/api"),
                module("http", "catalog/api/http"),
                module("other", "other"));

        List<UmlModuleGroup> retained = new UmlClassModuleTopologyPolicy().retainTopology(modules, Set.of("http"));

        assertEquals(List.of("catalog", "api", "http"), retained.stream().map(UmlModuleGroup::id).toList());
    }


    @Test
    void roundTripBetweenDetailAndOverviewKeepsSameModuleTopology() {
        List<UmlModuleGroup> modules = List.of(module("root", "catalog"), module("api", "catalog/api"));
        List<UmlClassNode> classes = List.of(node("a", "api"));
        UmlClassMultiLevelProjectionPolicy policy = new UmlClassMultiLevelProjectionPolicy();

        var detailBefore = policy.project(modules, classes, List.of(), Set.of(), UmlClassSemanticZoomLevel.DETAIL);
        var overview = policy.project(modules, classes, List.of(), Set.of(), UmlClassSemanticZoomLevel.OVERVIEW);
        var detailAfter = policy.project(modules, classes, List.of(), Set.of(), UmlClassSemanticZoomLevel.DETAIL);

        assertEquals(detailBefore.modules(), overview.modules());
        assertEquals(detailBefore.modules(), detailAfter.modules());
        assertEquals(detailBefore.classes(), detailAfter.classes());
    }

    private static UmlModuleGroup module(String id, String path) {
        return new UmlModuleGroup(id, id, path, "", "Source root: backend");
    }

    private static UmlClassNode node(String id, String moduleId) {
        return new UmlClassNode(id, moduleId, id, "com.acme", UmlClassKind.CLASS,
                UmlVisibility.PUBLIC, "", "", List.of(), "");
    }

    private static UmlClassRelation relation(String id, String source, String target) {
        return new UmlClassRelation(id, source, target, UmlRelationKind.DEPENDENCY, "", "", "");
    }
}
