package com.marcosmoreira.domainmodelstudio.application.umlclass;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertFalse;
import static org.junit.jupiter.api.Assertions.assertTrue;

import com.marcosmoreira.domainmodelstudio.application.visual.VisualElementLayoutIds;
import com.marcosmoreira.domainmodelstudio.domain.layout.DiagramLayout;
import com.marcosmoreira.domainmodelstudio.domain.layout.NodeLayout;
import com.marcosmoreira.domainmodelstudio.domain.notation.NotationType;
import com.marcosmoreira.domainmodelstudio.domain.umlclass.UmlClassDiagramDocument;
import com.marcosmoreira.domainmodelstudio.domain.umlclass.UmlClassKind;
import com.marcosmoreira.domainmodelstudio.domain.umlclass.UmlClassNode;
import com.marcosmoreira.domainmodelstudio.domain.umlclass.UmlModuleGroup;
import com.marcosmoreira.domainmodelstudio.domain.umlclass.UmlVisibility;
import java.time.LocalDate;
import java.util.List;
import org.junit.jupiter.api.Test;

class UmlClassRenderPipelineAuditTest {

    private final UmlClassRenderPipelineAudit audit = new UmlClassRenderPipelineAudit();

    @Test
    void identifiesMapperAsFirstBrokenStageWhenNeutralModelHadTypesButUmlIsEmpty() {
        var report = audit.auditMapping(4, emptyDocument());

        assertEquals(UmlClassRenderPipelineAudit.Stage.UML_MAPPING, report.stage());
        assertFalse(report.ready());
    }

    @Test
    void distinguishesEmptyActiveViewFromEmptyUmlDocument() {
        var report = audit.auditVisual(documentWithClass("a"), List.of(), DiagramLayout.empty(NotationType.CHEN));

        assertEquals(UmlClassRenderPipelineAudit.Stage.ACTIVE_VIEW, report.stage());
        assertEquals(1, report.umlClassCount());
    }

    @Test
    void identifiesMissingLayoutAndThenReadyCanvas() {
        UmlClassDiagramDocument document = documentWithClass("a");
        UmlClassNode node = document.classes().get(0);

        var missingLayout = audit.auditVisual(document, List.of(node), DiagramLayout.empty(NotationType.CHEN));
        assertEquals(UmlClassRenderPipelineAudit.Stage.VISUAL_LAYOUT, missingLayout.stage());
        assertEquals(List.of("a"), missingLayout.missingIds());

        DiagramLayout layout = new DiagramLayout(NotationType.CHEN,
                List.of(NodeLayout.at(VisualElementLayoutIds.umlClass("a").value(), 10, 20, 180, 90)),
                List.of());
        var pendingCanvas = audit.auditVisual(document, List.of(node), layout);
        assertEquals(UmlClassRenderPipelineAudit.Stage.CANVAS, pendingCanvas.stage());
        assertFalse(pendingCanvas.ready());

        var missingCanvas = audit.auditCanvas(document, List.of(node), layout, List.of());
        assertEquals(UmlClassRenderPipelineAudit.Stage.CANVAS, missingCanvas.stage());
        assertEquals(List.of("a"), missingCanvas.missingIds());

        var ready = audit.auditCanvas(document, List.of(node), layout, List.of("a"));
        assertEquals(UmlClassRenderPipelineAudit.Stage.READY, ready.stage());
        assertTrue(ready.ready());
    }

    private static UmlClassDiagramDocument emptyDocument() {
        return new UmlClassDiagramDocument("Vacío", "borrador", LocalDate.of(2026, 7, 4),
                List.of(), List.of(), List.of(), List.of(), "");
    }

    private static UmlClassDiagramDocument documentWithClass(String id) {
        UmlModuleGroup module = new UmlModuleGroup("mod", "Módulo", "mod", "", "");
        UmlClassNode node = new UmlClassNode(id, module.id(), "Clase " + id, "mod",
                UmlClassKind.CLASS, UmlVisibility.PUBLIC, "", "", List.of(), "");
        return new UmlClassDiagramDocument("Proyecto", "borrador", LocalDate.of(2026, 7, 4),
                List.of(module), List.of(node), List.of(), List.of(), "");
    }
}
