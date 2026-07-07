package com.marcosmoreira.domainmodelstudio.application.visual;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertFalse;
import static org.junit.jupiter.api.Assertions.assertTrue;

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

class Tanda066UmlScaleRegressionTest {

    @Test
    void layoutsAtOneHundredTwoHundredFiftyAndFiveHundredClassesRemainBalanced() {
        for (int classCount : List.of(100, 250, 500)) {
            Fixture fixture = fixture(classCount);
            UmlClassScalablePackingPlan plan = new UmlClassSubgraphPackingPolicy().plan(
                    fixture.classes(), fixture.relations(), metrics(fixture.classes()));

            assertEquals(classCount, plan.classCount());
            assertEquals(classCount, plan.placementByClassId().size());
            assertTrue(plan.width() > 0.0 && plan.height() > 0.0);
            double aspect = plan.width() / plan.height();
            assertTrue(aspect >= 0.30 && aspect <= 5.50,
                    () -> "Layout patológico para " + classCount + " clases: aspecto=" + aspect);
            assertComponentsDoNotOverlap(plan.components());
        }
    }

    @Test
    void secondaryCrossPackageDependenciesDoNotCollapseLargeRepositoryIntoOneComponent() {
        Fixture fixture = fixture(500);
        UmlClassScalablePackingPlan plan = new UmlClassSubgraphPackingPolicy().plan(
                fixture.classes(), fixture.relations(), metrics(fixture.classes()));

        assertTrue(plan.components().size() >= 20,
                () -> "Se esperaban múltiples componentes por package; hubo " + plan.components().size());
        assertFalse(plan.components().stream().anyMatch(component -> component.classIds().size() > 30),
                "Una dependencia secundaria no debería fabricar una megacomponente.");
    }

    private static Fixture fixture(int classCount) {
        int packageCount = classCount <= 100 ? 10 : classCount <= 250 ? 20 : 40;
        ArrayList<UmlClassNode> classes = new ArrayList<>();
        ArrayList<UmlClassRelation> relations = new ArrayList<>();
        for (int index = 0; index < classCount; index++) {
            int packageIndex = index % packageCount;
            String id = "c" + index;
            String packageName = "com.acme.p" + packageIndex;
            classes.add(node(id, "m" + (packageIndex % 8), packageName));
            if (index >= packageCount) {
                relations.add(relation("inherit-" + index, id, "c" + (index - packageCount),
                        UmlRelationKind.INHERITANCE));
            }
            if (index > 0 && index % 7 == 0) {
                relations.add(relation("dep-" + index, id, "c" + (index - 1),
                        UmlRelationKind.DEPENDENCY));
            }
        }
        return new Fixture(List.copyOf(classes), List.copyOf(relations));
    }

    private static void assertComponentsDoNotOverlap(List<UmlClassPackedComponent> components) {
        for (int left = 0; left < components.size(); left++) {
            for (int right = left + 1; right < components.size(); right++) {
                UmlClassPackedComponent a = components.get(left);
                UmlClassPackedComponent b = components.get(right);
                boolean overlap = a.x() < b.x() + b.width()
                        && a.x() + a.width() > b.x()
                        && a.y() < b.y() + b.height()
                        && a.y() + a.height() > b.y();
                assertFalse(overlap, () -> "Componentes solapados: " + a.id() + " / " + b.id());
            }
        }
    }

    private static Map<String, UmlClassBoxMetrics> metrics(List<UmlClassNode> classes) {
        Map<String, UmlClassBoxMetrics> metrics = new HashMap<>();
        for (int index = 0; index < classes.size(); index++) {
            UmlClassNode node = classes.get(index);
            double width = 210.0 + (index % 4) * 22.0;
            double height = 120.0 + (index % 5) * 18.0;
            metrics.put(node.id(), new UmlClassBoxMetrics(width, height, 0, 0));
        }
        return metrics;
    }

    private static UmlClassNode node(String id, String moduleId, String packageName) {
        return new UmlClassNode(id, moduleId, id, packageName, UmlClassKind.CLASS,
                UmlVisibility.PUBLIC, "", "", List.of(), "");
    }

    private static UmlClassRelation relation(
            String id,
            String source,
            String target,
            UmlRelationKind kind
    ) {
        return new UmlClassRelation(id, source, target, kind, "", "", "");
    }

    private record Fixture(List<UmlClassNode> classes, List<UmlClassRelation> relations) { }
}
