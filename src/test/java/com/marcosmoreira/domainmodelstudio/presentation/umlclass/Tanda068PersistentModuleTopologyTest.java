package com.marcosmoreira.domainmodelstudio.presentation.umlclass;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertTrue;

import com.marcosmoreira.domainmodelstudio.application.visual.UmlClassMultiLevelProjectionPolicy;
import com.marcosmoreira.domainmodelstudio.application.visual.UmlClassSemanticZoomLevel;
import com.marcosmoreira.domainmodelstudio.domain.umlclass.UmlClassDiagramDocument;
import com.marcosmoreira.domainmodelstudio.domain.umlclass.UmlClassKind;
import com.marcosmoreira.domainmodelstudio.domain.umlclass.UmlClassNode;
import com.marcosmoreira.domainmodelstudio.domain.umlclass.UmlModuleGroup;
import com.marcosmoreira.domainmodelstudio.domain.umlclass.UmlVisibility;
import java.time.LocalDate;
import java.util.List;
import java.util.Set;
import org.junit.jupiter.api.Test;

class Tanda068PersistentModuleTopologyTest {

    @Test
    void filteringLeafClassKeepsAncestorContainersAndCoverageSeparatesIndividualsFromSummaries() {
        List<UmlModuleGroup> modules = List.of(
                module("catalog", "catalog"),
                module("api", "catalog/api"),
                module("http", "catalog/api/http"),
                module("sales", "sales"));
        UmlClassNode controller = node("controller", "http");
        UmlClassDiagramDocument document = new UmlClassDiagramDocument(
                "demo", "borrador", LocalDate.of(2026, 7, 5), modules,
                List.of(controller), List.of(), List.of(), "");
        UmlClassDiagramFilterResult filtered = new UmlClassDiagramFilterEngine().apply(
                document, UmlClassDiagramFilterState.all());

        assertEquals(List.of("catalog", "api", "http"), filtered.modules().stream().map(UmlModuleGroup::id).toList());

        var overview = new UmlClassMultiLevelProjectionPolicy().project(
                filtered.modules(), filtered.classes(), filtered.relations(), Set.of(), UmlClassSemanticZoomLevel.OVERVIEW);
        UmlClassViewCoverageSnapshot coverage = new UmlClassViewCoveragePolicy().measure(
                document, null, filtered, filtered, overview);

        assertEquals(0, coverage.renderedClasses());
        assertEquals(1, coverage.aggregatedClasses());
        assertEquals(1, coverage.summarizedModules());
        assertTrue(coverage.metricsSummary().contains("1 resumidas en 1 módulo"));
    }

    private static UmlModuleGroup module(String id, String path) {
        return new UmlModuleGroup(id, id, path, "", "Source root: backend");
    }

    private static UmlClassNode node(String id, String moduleId) {
        return new UmlClassNode(id, moduleId, id, "com.acme", UmlClassKind.CLASS,
                UmlVisibility.PUBLIC, "", "", List.of(), "");
    }
}
