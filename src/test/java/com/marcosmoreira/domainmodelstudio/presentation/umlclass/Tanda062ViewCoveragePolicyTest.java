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
import com.marcosmoreira.domainmodelstudio.domain.umlclass.UmlModuleGroup;
import com.marcosmoreira.domainmodelstudio.domain.umlclass.UmlVisibility;
import java.time.LocalDate;
import java.util.List;
import java.util.Set;
import org.junit.jupiter.api.Test;

class Tanda062ViewCoveragePolicyTest {

    @Test
    void separatesViewFilteringFromZoomAggregation() {
        UmlModuleGroup module = new UmlModuleGroup("m", "Pedidos", "com.acme", "", "");
        List<UmlClassNode> allClasses = List.of(
                node("a"), node("b"), node("c"), node("d"));
        UmlClassDiagramView summary = new UmlClassDiagramView(
                "summary", UmlClassDiagramViewKind.SUMMARY, "Resumen", "",
                List.of(), List.of(), List.of("a", "b", "c"), List.of(), "");
        UmlClassDiagramDocument document = new UmlClassDiagramDocument(
                "Proyecto", "1", LocalDate.of(2026, 7, 5), List.of(module), allClasses,
                List.of(), List.of(summary), "");
        UmlClassDiagramFilterResult viewScoped = new UmlClassDiagramFilterResult(
                List.of(module), allClasses.subList(0, 3), List.of());
        UmlClassDiagramFilterResult filtered = new UmlClassDiagramFilterResult(
                List.of(module), allClasses.subList(0, 2), List.of());
        UmlClassMultiLevelProjection projection = new UmlClassMultiLevelProjection(
                UmlClassSemanticZoomLevel.OVERVIEW, List.of(module), List.of(node("a")),
                List.of(), Set.of("m"));

        UmlClassViewCoverageSnapshot snapshot = new UmlClassViewCoveragePolicy().measure(
                document, summary, viewScoped, filtered, projection);

        assertEquals(4, snapshot.totalClasses());
        assertEquals(3, snapshot.classesInView());
        assertEquals(2, snapshot.classesAfterFilters());
        assertEquals(1, snapshot.renderedClasses());
        assertEquals(1, snapshot.aggregatedClasses());
        assertEquals(1, snapshot.hiddenByView());
        assertEquals(1, snapshot.hiddenByFilters());
        assertTrue(snapshot.compactSummary().contains("4 en modelo"));
        assertTrue(snapshot.compactSummary().contains("3 incluidas por Resumen"));
        assertTrue(snapshot.compactSummary().contains("1 individuales"));
        assertTrue(snapshot.compactSummary().contains("1 resumidas en 1 módulo"));
        assertTrue(snapshot.detailSummary().contains("Resumen por módulos"));
    }

    private static UmlClassNode node(String id) {
        return new UmlClassNode(id, "m", id, "com.acme", UmlClassKind.CLASS,
                UmlVisibility.PUBLIC, "", "", List.of(), "");
    }
}
