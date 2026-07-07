package com.marcosmoreira.domainmodelstudio.infrastructure.svg.specialized;

import static org.junit.jupiter.api.Assertions.assertAll;
import static org.junit.jupiter.api.Assertions.assertTrue;

import com.marcosmoreira.domainmodelstudio.domain.behavior.BehaviorDiagramDocument;
import com.marcosmoreira.domainmodelstudio.domain.behavior.BehaviorDiagramKind;
import com.marcosmoreira.domainmodelstudio.domain.behavior.BehaviorEdge;
import com.marcosmoreira.domainmodelstudio.domain.behavior.BehaviorEdgeKind;
import com.marcosmoreira.domainmodelstudio.domain.behavior.BehaviorNode;
import com.marcosmoreira.domainmodelstudio.domain.behavior.BehaviorNodeKind;
import com.marcosmoreira.domainmodelstudio.domain.catalog.DiagramTypeId;
import com.marcosmoreira.domainmodelstudio.domain.diagram.DiagramProject;
import java.time.LocalDate;
import java.util.List;
import org.junit.jupiter.api.Test;

class SpecializedBehaviorSvgNotationTest {

    @Test
    void umlUseCaseSvgUsesSystemBoundaryEllipseActorAndDashedInclude() {
        BehaviorDiagramDocument document = new BehaviorDiagramDocument(
                "Ventas", "borrador", LocalDate.now(), BehaviorDiagramKind.UML_USE_CASE,
                List.of(
                        node("sistema", BehaviorNodeKind.SYSTEM_BOUNDARY, "Sistema de ventas"),
                        node("actor", BehaviorNodeKind.ACTOR, "Cajero"),
                        node("registrar", BehaviorNodeKind.USE_CASE, "Registrar venta"),
                        node("validar", BehaviorNodeKind.USE_CASE, "Validar stock")
                ),
                List.of(
                        edge("e1", "actor", "registrar", BehaviorEdgeKind.ASSOCIATION, ""),
                        edge("e2", "registrar", "validar", BehaviorEdgeKind.INCLUDE, "")
                ), "");
        DiagramProject project = DiagramProject.blank("ventas", "Ventas", DiagramTypeId.UML_USE_CASE).withBehaviorDiagram(document);

        String svg = new SpecializedVisualSvgDiagramExporter().export(project);

        assertAll(
                () -> assertTrue(svg.contains("node-behavior-system-boundary")),
                () -> assertTrue(svg.contains("system-boundary-box")),
                () -> assertTrue(svg.contains("actor-head")),
                () -> assertTrue(svg.contains("use-case-ellipse")),
                () -> assertTrue(svg.contains("connector-behavior-include")),
                () -> assertTrue(svg.contains("&lt;&lt;include&gt;&gt;"))
        );
    }

    @Test
    void umlStateSvgUsesInitialFinalSymbolsAndTransitionClass() {
        BehaviorDiagramDocument document = new BehaviorDiagramDocument(
                "Compra", "borrador", LocalDate.now(), BehaviorDiagramKind.UML_STATE,
                List.of(
                        node("inicio", BehaviorNodeKind.INITIAL_STATE, "Inicio"),
                        node("draft", BehaviorNodeKind.STATE, "DRAFT"),
                        node("fin", BehaviorNodeKind.FINAL_STATE, "Cerrada")
                ),
                List.of(
                        edge("t1", "inicio", "draft", BehaviorEdgeKind.TRANSITION, "crear"),
                        edge("t2", "draft", "fin", BehaviorEdgeKind.TRANSITION, "confirmar")
                ), "");
        DiagramProject project = DiagramProject.blank("compra", "Compra", DiagramTypeId.UML_STATE).withBehaviorDiagram(document);

        String svg = new SpecializedVisualSvgDiagramExporter().export(project);

        assertAll(
                () -> assertTrue(svg.contains("state-initial-dot")),
                () -> assertTrue(svg.contains("state-final-outer")),
                () -> assertTrue(svg.contains("state-box")),
                () -> assertTrue(svg.contains("connector-behavior-transition"))
        );
    }

    private static BehaviorNode node(String id, BehaviorNodeKind kind, String name) {
        return new BehaviorNode(id, kind, name, "", "", "", 0);
    }

    private static BehaviorEdge edge(String id, String source, String target, BehaviorEdgeKind kind, String label) {
        return new BehaviorEdge(id, source, target, kind, label, "", "");
    }
}
