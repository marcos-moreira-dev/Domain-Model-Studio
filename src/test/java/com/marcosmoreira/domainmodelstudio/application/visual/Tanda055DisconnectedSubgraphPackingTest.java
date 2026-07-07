package com.marcosmoreira.domainmodelstudio.application.visual;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertFalse;
import static org.junit.jupiter.api.Assertions.assertTrue;
import static org.junit.jupiter.api.Assertions.assertTimeoutPreemptively;

import com.marcosmoreira.domainmodelstudio.domain.diagram.DiagramElementId;
import com.marcosmoreira.domainmodelstudio.domain.layout.DiagramPoint;
import com.marcosmoreira.domainmodelstudio.domain.umlclass.UmlClassDiagramDocument;
import com.marcosmoreira.domainmodelstudio.domain.umlclass.UmlClassKind;
import com.marcosmoreira.domainmodelstudio.domain.umlclass.UmlClassNode;
import com.marcosmoreira.domainmodelstudio.domain.umlclass.UmlClassRelation;
import com.marcosmoreira.domainmodelstudio.domain.umlclass.UmlModuleGroup;
import com.marcosmoreira.domainmodelstudio.domain.umlclass.UmlRelationKind;
import com.marcosmoreira.domainmodelstudio.domain.umlclass.UmlVisibility;
import java.time.Duration;
import java.time.LocalDate;
import java.util.ArrayList;
import java.util.Collections;
import java.util.HashMap;
import java.util.List;
import java.util.Map;
import org.junit.jupiter.api.Test;

class Tanda055DisconnectedSubgraphPackingTest {

    private final UmlClassWeaklyConnectedComponentsPolicy components =
            new UmlClassWeaklyConnectedComponentsPolicy();
    private final UmlClassSubgraphPackingPolicy packing = new UmlClassSubgraphPackingPolicy();

    @Test
    void weakComponentsIncludeIsolatedClassesAndAreDeterministic() {
        List<UmlClassNode> nodes = List.of(node("a"), node("b"), node("c"), node("d"), node("e"));
        List<UmlClassRelation> relations = List.of(dep("ab", "a", "b"), dep("cd", "c", "d"));

        var first = components.analyze(nodes, relations);
        var reversedNodes = new ArrayList<>(nodes);
        var reversedRelations = new ArrayList<>(relations);
        Collections.reverse(reversedNodes);
        Collections.reverse(reversedRelations);
        var second = components.analyze(reversedNodes, reversedRelations);

        assertEquals(first, second);
        assertEquals(3, first.size());
        assertEquals(List.of("a", "b"), first.get(0).classIds());
        assertEquals(List.of("c", "d"), first.get(1).classIds());
        assertEquals(List.of("e"), first.get(2).classIds());
    }

    @Test
    void packsThreeHundredClassesAcrossThirtySubgraphsWithoutComponentOverlap() {
        assertTimeoutPreemptively(Duration.ofSeconds(8), () -> {
            Fixture fixture = fixture(30, 10);
            UmlClassScalablePackingPlan plan = packing.plan(fixture.nodes, fixture.relations, fixture.metrics);

            assertEquals(300, plan.classCount());
            assertEquals(30, plan.components().size());
            assertEquals(300, plan.placementByClassId().size());
            assertNoComponentOverlaps(plan.components());

            var reversedNodes = new ArrayList<>(fixture.nodes);
            var reversedRelations = new ArrayList<>(fixture.relations);
            Collections.reverse(reversedNodes);
            Collections.reverse(reversedRelations);
            UmlClassScalablePackingPlan repeated = packing.plan(reversedNodes, reversedRelations, fixture.metrics);
            assertEquals(plan.placementByClassId(), repeated.placementByClassId());
            assertEquals(plan.components(), repeated.components());
        });
    }

    @Test
    void denseTwoLayerGraphKeepsHierarchicalPlanningBounded() {
        assertTimeoutPreemptively(Duration.ofSeconds(10), () -> {
            int side = 120;
            List<UmlClassNode> nodes = new ArrayList<>();
            List<UmlClassRelation> relations = new ArrayList<>();
            for (int index = 0; index < side; index++) {
                nodes.add(node("s" + index));
                nodes.add(node("t" + index));
            }
            int relationIndex = 0;
            for (int source = 0; source < side; source++) {
                for (int target = 0; target < side; target++) {
                    if ((source + target) % 3 == 0) {
                        relations.add(dep("dense-" + relationIndex++, "s" + source, "t" + target));
                    }
                }
            }

            UmlClassHierarchicalLayoutPlan plan = new UmlClassHierarchicalLayoutPolicy().plan(nodes, relations);

            assertEquals(240, plan.orderedClassIds().size());
            assertEquals(2, plan.layers().size());
            assertTrue(plan.crossingsAfterMinimization() <= plan.crossingsBeforeMinimization());
        });
    }

    @Test
    void realUmlGeneratorConsumesPackedCoordinatesForManyDisconnectedClasses() {
        UmlModuleGroup module = new UmlModuleGroup("bulk", "Bulk", "com.acme.bulk", "", "");
        List<UmlClassNode> nodes = new ArrayList<>();
        for (int index = 0; index < 120; index++) {
            nodes.add(new UmlClassNode("n" + index, module.id(), "Node" + index, "com.acme.bulk",
                    UmlClassKind.CLASS, UmlVisibility.PUBLIC, "", "", List.of(), ""));
        }
        UmlClassDiagramDocument document = new UmlClassDiagramDocument(
                "T055", "borrador", LocalDate.of(2026, 7, 5), List.of(module), nodes, List.of(), "");

        List<VisualNodeReference> references = new UmlClassLayoutPolicy().visualReferences(document, 0);
        Map<DiagramElementId, DiagramPoint> positions = new DefaultVisualLayoutGenerator().positionsFor(references);
        List<VisualNodeReference> classReferences = references.stream()
                .filter(reference -> reference.layoutId().value().startsWith("uml-class:"))
                .toList();

        assertEquals(120, classReferences.size());
        assertTrue(classReferences.stream().allMatch(VisualNodeReference::hasPackedCoordinates));
        assertEquals(121, positions.size());
        assertNoNodeOverlaps(classReferences, positions);
    }

    private static void assertNoComponentOverlaps(List<UmlClassPackedComponent> components) {
        for (int left = 0; left < components.size(); left++) {
            for (int right = left + 1; right < components.size(); right++) {
                UmlClassPackedComponent a = components.get(left);
                UmlClassPackedComponent b = components.get(right);
                assertFalse(a.x() < b.right() && a.right() > b.x()
                                && a.y() < b.bottom() && a.bottom() > b.y(),
                        () -> "Componentes solapadas: " + a.id() + " / " + b.id());
            }
        }
    }

    private static void assertNoNodeOverlaps(
            List<VisualNodeReference> nodes,
            Map<DiagramElementId, DiagramPoint> positions
    ) {
        for (int left = 0; left < nodes.size(); left++) {
            for (int right = left + 1; right < nodes.size(); right++) {
                VisualNodeReference a = nodes.get(left);
                VisualNodeReference b = nodes.get(right);
                DiagramPoint ap = positions.get(a.layoutId());
                DiagramPoint bp = positions.get(b.layoutId());
                assertFalse(ap.x() < bp.x() + b.preferredWidth()
                                && ap.x() + a.preferredWidth() > bp.x()
                                && ap.y() < bp.y() + b.preferredHeight()
                                && ap.y() + a.preferredHeight() > bp.y(),
                        () -> "Nodos solapados: " + a.layoutId() + " / " + b.layoutId());
            }
        }
    }

    private static Fixture fixture(int componentCount, int nodesPerComponent) {
        List<UmlClassNode> nodes = new ArrayList<>();
        List<UmlClassRelation> relations = new ArrayList<>();
        Map<String, UmlClassBoxMetrics> metrics = new HashMap<>();
        for (int component = 0; component < componentCount; component++) {
            for (int index = 0; index < nodesPerComponent; index++) {
                String id = "c" + component + "n" + index;
                nodes.add(node(id));
                metrics.put(id, new UmlClassBoxMetrics(
                        220.0 + (index % 3) * 30.0,
                        120.0 + (index % 4) * 20.0,
                        0,
                        0));
                if (index > 0) {
                    relations.add(dep("r" + component + "_" + index,
                            "c" + component + "n" + (index - 1), id));
                }
            }
        }
        return new Fixture(nodes, relations, metrics);
    }

    private static UmlClassNode node(String id) {
        return new UmlClassNode(id, "m", id, "com.acme", UmlClassKind.CLASS,
                UmlVisibility.PUBLIC, "", "", List.of(), "");
    }

    private static UmlClassRelation dep(String id, String source, String target) {
        return new UmlClassRelation(id, source, target, UmlRelationKind.DEPENDENCY, "", "", "");
    }

    private record Fixture(
            List<UmlClassNode> nodes,
            List<UmlClassRelation> relations,
            Map<String, UmlClassBoxMetrics> metrics
    ) { }
}
