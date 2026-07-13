package com.marcosmoreira.domainmodelstudio.application.visual;

import static org.junit.jupiter.api.Assertions.assertEquals;

import com.marcosmoreira.domainmodelstudio.domain.behavior.BehaviorDiagramDocument;
import com.marcosmoreira.domainmodelstudio.domain.behavior.BehaviorDiagramKind;
import com.marcosmoreira.domainmodelstudio.domain.behavior.BehaviorNode;
import com.marcosmoreira.domainmodelstudio.domain.behavior.BehaviorNodeKind;
import com.marcosmoreira.domainmodelstudio.domain.catalog.DiagramTypeId;
import com.marcosmoreira.domainmodelstudio.domain.diagram.DiagramProject;
import com.marcosmoreira.domainmodelstudio.domain.layout.NodeLayout;
import java.time.LocalDate;
import java.util.List;
import org.junit.jupiter.api.Test;

class UseCaseBoundaryIsolationTest {

    @Test void movingOneUseCaseDoesNotResizeEverySystemBoundary() {
        BehaviorNode boundaryOne = node("b1", BehaviorNodeKind.SYSTEM_BOUNDARY, "Sistema uno", "uno");
        BehaviorNode boundaryTwo = node("b2", BehaviorNodeKind.SYSTEM_BOUNDARY, "Sistema dos", "dos");
        BehaviorNode useCaseOne = node("u1", BehaviorNodeKind.USE_CASE, "Caso uno", "uno");
        BehaviorNode useCaseTwo = node("u2", BehaviorNodeKind.USE_CASE, "Caso dos", "dos");
        List<BehaviorNode> nodes = List.of(boundaryOne, boundaryTwo, useCaseOne, useCaseTwo);
        BehaviorDiagramDocument document = new BehaviorDiagramDocument(
                "Casos", "borrador", LocalDate.now(), BehaviorDiagramKind.UML_USE_CASE, nodes, List.of(), "");
        VisualLayoutService layouts = new VisualLayoutService();
        DiagramProject project = layouts.ensureVisualLayout(
                DiagramProject.blank("uc", "Casos", DiagramTypeId.UML_USE_CASE).withBehaviorDiagram(document));
        var active = project.layouts().activeLayout()
                .withNode(at("b1", 0, 0, 760, 560))
                .withNode(at("b2", 900, 0, 760, 560))
                .withNode(at("u1", 100, 120, 205, 86))
                .withNode(at("u2", 1000, 120, 205, 86));
        project = project.withLayouts(project.layouts().withLayout(active));
        NodeLayout untouchedBefore = active.nodeFor(VisualElementLayoutIds.behaviorNode("b2")).orElseThrow();

        DiagramProject moved = new UseCaseBoundaryLayoutSupport().moveNode(
                project, BehaviorDiagramKind.UML_USE_CASE, nodes, "u1", 430, 280);
        NodeLayout untouchedAfter = moved.layouts().activeLayout()
                .nodeFor(VisualElementLayoutIds.behaviorNode("b2")).orElseThrow();

        assertEquals(untouchedBefore.x(), untouchedAfter.x());
        assertEquals(untouchedBefore.y(), untouchedAfter.y());
        assertEquals(untouchedBefore.width(), untouchedAfter.width());
        assertEquals(untouchedBefore.height(), untouchedAfter.height());
    }

    private static BehaviorNode node(String id, BehaviorNodeKind kind, String name, String owner) {
        return new BehaviorNode(id, kind, name, owner, "", "", 0);
    }

    private static NodeLayout at(String id, double x, double y, double width, double height) {
        return NodeLayout.at(VisualElementLayoutIds.behaviorNode(id).value(), x, y, width, height);
    }
}
