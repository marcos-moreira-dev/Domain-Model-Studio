package com.marcosmoreira.domainmodelstudio.application.visual;

import static org.junit.jupiter.api.Assertions.assertFalse;
import static org.junit.jupiter.api.Assertions.assertTrue;

import com.marcosmoreira.domainmodelstudio.domain.behavior.BehaviorDiagramDocument;
import com.marcosmoreira.domainmodelstudio.domain.behavior.BehaviorDiagramKind;
import com.marcosmoreira.domainmodelstudio.domain.behavior.BehaviorNode;
import com.marcosmoreira.domainmodelstudio.domain.behavior.BehaviorNodeKind;
import com.marcosmoreira.domainmodelstudio.domain.catalog.DiagramTypeId;
import com.marcosmoreira.domainmodelstudio.domain.diagram.DiagramProject;
import com.marcosmoreira.domainmodelstudio.domain.layout.DiagramLayout;
import com.marcosmoreira.domainmodelstudio.domain.layout.NodeLayout;
import java.time.LocalDate;
import java.util.ArrayList;
import java.util.List;
import org.junit.jupiter.api.Test;

class UseCaseAutoLayoutGridTest {

    @Test
    void longUseCasesUseDynamicGridWithoutOverlapsAndStayInsideBoundary() {
        List<BehaviorNode> nodes = new ArrayList<>();
        nodes.add(new BehaviorNode("sistema", BehaviorNodeKind.SYSTEM_BOUNDARY, "Sistema", "", "", "", 0));
        nodes.add(new BehaviorNode("actor", BehaviorNodeKind.ACTOR, "Administración", "", "actor principal", "", 0));
        for (int index = 0; index < 12; index++) {
            nodes.add(new BehaviorNode("cu-" + index, BehaviorNodeKind.USE_CASE,
                    "CU-OPT-ACC-" + index + " · Activar una instalación nueva con su organización y sede", "", "", "", 0));
        }
        BehaviorDiagramDocument document = new BehaviorDiagramDocument(
                "UENS", "borrador", LocalDate.of(2026, 5, 16), BehaviorDiagramKind.UML_USE_CASE,
                nodes, List.of(), "");
        DiagramProject project = DiagramProject.blank("use-case", "Casos de uso", DiagramTypeId.UML_USE_CASE)
                .withBehaviorDiagram(document);

        DiagramLayout layout = new VisualLayoutService().regenerateVisualLayout(project).layouts().activeLayout();
        NodeLayout boundary = layout.nodeFor(VisualElementLayoutIds.behaviorNode("sistema")).orElseThrow();
        List<NodeLayout> useCases = new ArrayList<>();
        for (int index = 0; index < 12; index++) {
            useCases.add(layout.nodeFor(VisualElementLayoutIds.behaviorNode("cu-" + index)).orElseThrow());
        }

        for (NodeLayout useCase : useCases) {
            assertTrue(useCase.x() > boundary.x() && useCase.y() > boundary.y());
            assertTrue(useCase.x() + useCase.width() < boundary.x() + boundary.width());
            assertTrue(useCase.y() + useCase.height() < boundary.y() + boundary.height());
        }
        for (int first = 0; first < useCases.size(); first++) {
            for (int second = first + 1; second < useCases.size(); second++) {
                NodeLayout a = useCases.get(first);
                NodeLayout b = useCases.get(second);
                boolean overlap = a.x() < b.x() + b.width() && b.x() < a.x() + a.width()
                        && a.y() < b.y() + b.height() && b.y() < a.y() + a.height();
                assertFalse(overlap, "Los óvalos " + first + " y " + second + " no deben solaparse");
            }
        }
        long distinctColumns = useCases.stream().mapToDouble(NodeLayout::x).distinct().count();
        assertTrue(distinctColumns > 2, "Con doce casos de uso el grid debe abrir más de dos columnas");
    }
}
