package com.marcosmoreira.domainmodelstudio.application.visual;

import static org.junit.jupiter.api.Assertions.assertEquals;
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

class Tanda066SemanticZoomRegressionTest {

    @Test
    void sameLargeModelKeepsSemanticPopulationAcrossZoomLevels() {
        Fixture fixture = fixture(10, 50);
        UmlClassMultiLevelProjectionPolicy policy = new UmlClassMultiLevelProjectionPolicy();

        UmlClassMultiLevelProjection detail = policy.project(
                fixture.modules(), fixture.classes(), fixture.relations(), Set.of(),
                UmlClassSemanticZoomLevel.DETAIL);
        UmlClassMultiLevelProjection structure = policy.project(
                fixture.modules(), fixture.classes(), fixture.relations(), Set.of(),
                UmlClassSemanticZoomLevel.STRUCTURE);
        UmlClassMultiLevelProjection overview = policy.project(
                fixture.modules(), fixture.classes(), fixture.relations(), Set.of(),
                UmlClassSemanticZoomLevel.OVERVIEW);

        assertEquals(500, detail.classes().size());
        assertEquals(500, structure.classes().size());
        assertEquals(0, overview.classes().size());
        assertEquals(10, overview.effectiveCollapsedModuleIds().size());
        assertEquals(500, fixture.classes().size(), "El zoom no puede mutar el modelo neutral.");
        assertTrue(overview.relations().stream().allMatch(relation ->
                relation.source().kind() == UmlClassProjectionEndpointKind.MODULE
                        || relation.target().kind() == UmlClassProjectionEndpointKind.MODULE));
    }

    @Test
    void overviewAggregationIsDeterministicWhenInputOrderChanges() {
        Fixture fixture = fixture(8, 20);
        UmlClassMultiLevelProjectionPolicy policy = new UmlClassMultiLevelProjectionPolicy();
        UmlClassMultiLevelProjection first = policy.project(
                fixture.modules(), fixture.classes(), fixture.relations(), Set.of(),
                UmlClassSemanticZoomLevel.OVERVIEW);

        ArrayList<UmlClassNode> reversedClasses = new ArrayList<>(fixture.classes());
        ArrayList<UmlClassRelation> reversedRelations = new ArrayList<>(fixture.relations());
        Collections.reverse(reversedClasses);
        Collections.reverse(reversedRelations);
        UmlClassMultiLevelProjection second = policy.project(
                fixture.modules(), reversedClasses, reversedRelations, Set.of(),
                UmlClassSemanticZoomLevel.OVERVIEW);

        assertEquals(first.effectiveCollapsedModuleIds(), second.effectiveCollapsedModuleIds());
        assertEquals(first.relations(), second.relations());
    }

    @Test
    void semanticZoomBoundariesRemainStable() {
        UmlClassSemanticZoomPolicy policy = new UmlClassSemanticZoomPolicy();

        assertEquals(UmlClassSemanticZoomLevel.OVERVIEW,
                policy.levelFor(UmlClassSemanticZoomPolicy.OVERVIEW_MAX_ZOOM));
        assertEquals(UmlClassSemanticZoomLevel.STRUCTURE,
                policy.levelFor(Math.nextUp(UmlClassSemanticZoomPolicy.OVERVIEW_MAX_ZOOM)));
        assertEquals(UmlClassSemanticZoomLevel.STRUCTURE,
                policy.levelFor(Math.nextDown(UmlClassSemanticZoomPolicy.DETAIL_MIN_ZOOM)));
        assertEquals(UmlClassSemanticZoomLevel.DETAIL,
                policy.levelFor(UmlClassSemanticZoomPolicy.DETAIL_MIN_ZOOM));
    }

    private static Fixture fixture(int moduleCount, int classesPerModule) {
        ArrayList<UmlModuleGroup> modules = new ArrayList<>();
        ArrayList<UmlClassNode> classes = new ArrayList<>();
        ArrayList<UmlClassRelation> relations = new ArrayList<>();
        for (int module = 0; module < moduleCount; module++) {
            String moduleId = "m" + module;
            modules.add(new UmlModuleGroup(moduleId, "Módulo " + module,
                    "com.acme.m" + module, "", ""));
            for (int index = 0; index < classesPerModule; index++) {
                String id = moduleId + "c" + index;
                classes.add(node(id, moduleId, "com.acme.m" + module));
                if (index > 0) {
                    relations.add(relation("local-" + id, id, moduleId + "c" + (index - 1)));
                }
            }
            if (module > 0) {
                relations.add(relation("cross-" + module, moduleId + "c0", "m" + (module - 1) + "c0"));
            }
        }
        return new Fixture(List.copyOf(modules), List.copyOf(classes), List.copyOf(relations));
    }

    private static UmlClassNode node(String id, String moduleId, String packageName) {
        return new UmlClassNode(id, moduleId, id, packageName, UmlClassKind.CLASS,
                UmlVisibility.PUBLIC, "", "", List.of(), "");
    }

    private static UmlClassRelation relation(String id, String source, String target) {
        return new UmlClassRelation(id, source, target, UmlRelationKind.DEPENDENCY, "", "", "");
    }

    private record Fixture(
            List<UmlModuleGroup> modules,
            List<UmlClassNode> classes,
            List<UmlClassRelation> relations
    ) { }
}
