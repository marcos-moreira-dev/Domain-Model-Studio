package com.marcosmoreira.domainmodelstudio.presentation.umlclass;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertTrue;

import com.marcosmoreira.domainmodelstudio.application.visual.UmlClassMultiLevelProjection;
import com.marcosmoreira.domainmodelstudio.application.visual.UmlClassSemanticZoomLevel;
import com.marcosmoreira.domainmodelstudio.domain.umlclass.UmlClassDiagramDocument;
import com.marcosmoreira.domainmodelstudio.domain.umlclass.UmlClassDiagramView;
import com.marcosmoreira.domainmodelstudio.domain.umlclass.UmlClassDiagramViewKind;
import com.marcosmoreira.domainmodelstudio.domain.umlclass.UmlClassKind;
import com.marcosmoreira.domainmodelstudio.domain.umlclass.UmlClassNode;
import com.marcosmoreira.domainmodelstudio.domain.umlclass.UmlVisibility;
import com.marcosmoreira.domainmodelstudio.domain.umlclass.UmlModuleGroup;
import java.time.LocalDate;
import java.util.ArrayList;
import java.util.List;
import java.util.Set;
import org.junit.jupiter.api.Test;

class Tanda066CoverageRegressionTest {

    @Test
    void largeSummarySeparatesViewFilterAndZoomLossWithoutSilentDisappearance() {
        List<UmlClassNode> all = classes(500);
        UmlClassDiagramView summary = new UmlClassDiagramView(
                "summary", UmlClassDiagramViewKind.SUMMARY, "Resumen", "",
                List.of(), List.of(), ids(all.subList(0, 420)), List.of(), "");
        List<UmlModuleGroup> modules = modules(10);
        UmlClassDiagramDocument document = new UmlClassDiagramDocument(
                "Proyecto", "1", LocalDate.of(2026, 7, 5), modules, all,
                List.of(), List.of(summary), "");
        UmlClassDiagramFilterResult viewScoped = new UmlClassDiagramFilterResult(
                List.of(), all.subList(0, 420), List.of());
        UmlClassDiagramFilterResult filtered = new UmlClassDiagramFilterResult(
                List.of(), all.subList(0, 390), List.of());
        UmlClassMultiLevelProjection overview = new UmlClassMultiLevelProjection(
                UmlClassSemanticZoomLevel.OVERVIEW, modules, List.of(), List.of(),
                modules.stream().map(UmlModuleGroup::id).collect(java.util.stream.Collectors.toSet()));

        UmlClassViewCoverageSnapshot snapshot = new UmlClassViewCoveragePolicy().measure(
                document, summary, viewScoped, filtered, overview);

        assertEquals(500, snapshot.totalClasses());
        assertEquals(420, snapshot.classesInView());
        assertEquals(390, snapshot.classesAfterFilters());
        assertEquals(0, snapshot.renderedClasses());
        assertEquals(390, snapshot.aggregatedClasses());
        assertEquals(80, snapshot.hiddenByView());
        assertEquals(30, snapshot.hiddenByFilters());
        assertEquals(10, snapshot.summarizedModules());
        assertTrue(snapshot.compactSummary().contains("500 en modelo"));
        assertTrue(snapshot.compactSummary().contains("420 incluidas por Resumen"));
        assertTrue(snapshot.compactSummary().contains("390 tras filtros"));
        assertTrue(snapshot.compactSummary().contains("0 individuales"));
        assertTrue(snapshot.compactSummary().contains("390 resumidas en 10 módulos"));
    }

    private static List<UmlClassNode> classes(int count) {
        ArrayList<UmlClassNode> result = new ArrayList<>();
        for (int index = 0; index < count; index++) {
            result.add(new UmlClassNode("c" + index, "m" + (index % 10), "C" + index,
                    "com.acme.p" + (index % 25), UmlClassKind.CLASS,
                    UmlVisibility.PUBLIC, "", "", List.of(), ""));
        }
        return List.copyOf(result);
    }

    private static List<UmlModuleGroup> modules(int count) {
        ArrayList<UmlModuleGroup> result = new ArrayList<>();
        for (int index = 0; index < count; index++) {
            result.add(new UmlModuleGroup("m" + index, "M" + index, "com.acme.m" + index, "", ""));
        }
        return List.copyOf(result);
    }

    private static List<String> ids(List<UmlClassNode> classes) {
        return classes.stream().map(UmlClassNode::id).toList();
    }
}
