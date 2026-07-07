package com.marcosmoreira.domainmodelstudio.application.visual;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertFalse;
import static org.junit.jupiter.api.Assertions.assertTrue;

import com.marcosmoreira.domainmodelstudio.domain.diagram.DiagramElementId;
import com.marcosmoreira.domainmodelstudio.domain.layout.DiagramPoint;
import com.marcosmoreira.domainmodelstudio.domain.umlclass.UmlClassKind;
import com.marcosmoreira.domainmodelstudio.domain.umlclass.UmlClassNode;
import com.marcosmoreira.domainmodelstudio.domain.umlclass.UmlClassRelation;
import com.marcosmoreira.domainmodelstudio.domain.umlclass.UmlRelationKind;
import com.marcosmoreira.domainmodelstudio.domain.umlclass.UmlVisibility;
import java.util.ArrayList;
import java.util.HashMap;
import java.util.List;
import java.util.Map;
import org.junit.jupiter.api.Test;

class Tanda063ProfessionalUmlLayoutTest {

    @Test
    void crossPackageDependenciesDoNotMergePackagesIntoOneHugeSubgraph() {
        List<UmlClassNode> nodes = List.of(
                node("a", "m", "com.acme.sales"),
                node("b", "m", "com.acme.sales"),
                node("c", "m", "com.acme.billing"),
                node("d", "m", "com.acme.billing"));
        List<UmlClassRelation> relations = List.of(
                relation("ab", "a", "b", UmlRelationKind.DEPENDENCY),
                relation("bc", "b", "c", UmlRelationKind.DEPENDENCY),
                relation("cd", "c", "d", UmlRelationKind.DEPENDENCY));

        UmlClassScalablePackingPlan plan = new UmlClassSubgraphPackingPolicy()
                .plan(nodes, relations, metrics(nodes));

        assertEquals(2, plan.components().size());
        assertTrue(plan.components().stream().anyMatch(component -> component.classIds().equals(List.of("a", "b"))));
        assertTrue(plan.components().stream().anyMatch(component -> component.classIds().equals(List.of("c", "d"))));
    }

    @Test
    void inheritanceDefinesHierarchyWhileSecondaryDependencyDoesNotDistortIt() {
        List<UmlClassNode> nodes = List.of(
                node("parent", "m", "com.acme"),
                node("child", "m", "com.acme"),
                node("utility", "m", "com.acme"));
        List<UmlClassRelation> relations = List.of(
                relation("inheritance", "child", "parent", UmlRelationKind.INHERITANCE),
                relation("noise", "child", "utility", UmlRelationKind.DEPENDENCY));

        UmlClassScalablePackingPlan plan = new UmlClassSubgraphPackingPolicy()
                .plan(nodes, relations, metrics(nodes));

        assertEquals(0, plan.placementByClassId().get("parent").hierarchyLevel());
        assertEquals(1, plan.placementByClassId().get("child").hierarchyLevel());
        assertEquals(0, plan.placementByClassId().get("utility").hierarchyLevel());
    }

    @Test
    void modulePackingAvoidsPathologicallyVerticalCanvasAndIsDeterministic() {
        List<VisualNodeReference> references = moduleReferences();
        DefaultVisualLayoutGenerator generator = new DefaultVisualLayoutGenerator();

        Map<DiagramElementId, DiagramPoint> first = generator.positionsFor(references);
        List<VisualNodeReference> reversed = new ArrayList<>(references);
        java.util.Collections.reverse(reversed);
        Map<DiagramElementId, DiagramPoint> second = generator.positionsFor(reversed);

        assertEquals(first, second);
        Bounds bounds = moduleBounds(references, first);
        double aspect = bounds.width() / bounds.height();
        assertTrue(aspect >= 0.70 && aspect <= 3.80, () -> "Aspecto patológico: " + aspect);
        assertNoModuleOverlaps(references, first);
    }

    private static List<VisualNodeReference> moduleReferences() {
        ArrayList<VisualNodeReference> references = new ArrayList<>();
        for (int index = 0; index < 8; index++) {
            int base = index * 1000;
            references.add(new VisualNodeReference(
                    new DiagramElementId("uml-module:m" + index),
                    720.0 + (index % 3) * 300.0,
                    420.0 + (index % 2) * 480.0,
                    base));
            references.add(new VisualNodeReference(
                    new DiagramElementId("uml-class:c" + index),
                    260.0,
                    180.0,
                    base + 1,
                    0,
                    0,
                    28.0,
                    28.0));
        }
        return List.copyOf(references);
    }

    private static Bounds moduleBounds(
            List<VisualNodeReference> references,
            Map<DiagramElementId, DiagramPoint> positions
    ) {
        double minX = Double.MAX_VALUE;
        double minY = Double.MAX_VALUE;
        double maxX = 0.0;
        double maxY = 0.0;
        for (VisualNodeReference reference : references) {
            if (!reference.layoutId().value().startsWith("uml-module:")) continue;
            DiagramPoint position = positions.get(reference.layoutId());
            minX = Math.min(minX, position.x());
            minY = Math.min(minY, position.y());
            maxX = Math.max(maxX, position.x() + reference.preferredWidth());
            maxY = Math.max(maxY, position.y() + reference.preferredHeight());
        }
        return new Bounds(maxX - minX, maxY - minY);
    }

    private static void assertNoModuleOverlaps(
            List<VisualNodeReference> references,
            Map<DiagramElementId, DiagramPoint> positions
    ) {
        List<VisualNodeReference> modules = references.stream()
                .filter(reference -> reference.layoutId().value().startsWith("uml-module:"))
                .toList();
        for (int left = 0; left < modules.size(); left++) {
            for (int right = left + 1; right < modules.size(); right++) {
                VisualNodeReference a = modules.get(left);
                VisualNodeReference b = modules.get(right);
                DiagramPoint ap = positions.get(a.layoutId());
                DiagramPoint bp = positions.get(b.layoutId());
                assertFalse(ap.x() < bp.x() + b.preferredWidth()
                                && ap.x() + a.preferredWidth() > bp.x()
                                && ap.y() < bp.y() + b.preferredHeight()
                                && ap.y() + a.preferredHeight() > bp.y(),
                        () -> "Módulos solapados: " + a.layoutId() + " / " + b.layoutId());
            }
        }
    }

    private static Map<String, UmlClassBoxMetrics> metrics(List<UmlClassNode> nodes) {
        Map<String, UmlClassBoxMetrics> metrics = new HashMap<>();
        nodes.forEach(node -> metrics.put(node.id(), new UmlClassBoxMetrics(220.0, 140.0, 0, 0)));
        return metrics;
    }

    private static UmlClassNode node(String id, String moduleId, String packageName) {
        return new UmlClassNode(id, moduleId, id, packageName, UmlClassKind.CLASS,
                UmlVisibility.PUBLIC, "", "", List.of(), "");
    }

    private static UmlClassRelation relation(String id, String source, String target, UmlRelationKind kind) {
        return new UmlClassRelation(id, source, target, kind, "", "", "");
    }

    private record Bounds(double width, double height) { }
}
