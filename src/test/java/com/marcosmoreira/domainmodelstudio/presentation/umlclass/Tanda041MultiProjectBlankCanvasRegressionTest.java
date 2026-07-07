package com.marcosmoreira.domainmodelstudio.presentation.umlclass;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertNotNull;
import static org.junit.jupiter.api.Assertions.assertTrue;

import com.marcosmoreira.domainmodelstudio.application.umlclass.AddUmlClassUseCase;
import com.marcosmoreira.domainmodelstudio.application.umlclass.AddUmlMemberUseCase;
import com.marcosmoreira.domainmodelstudio.application.umlclass.AddUmlModuleUseCase;
import com.marcosmoreira.domainmodelstudio.application.umlclass.AddUmlRelationUseCase;
import com.marcosmoreira.domainmodelstudio.application.umlclass.RemoveUmlClassDiagramItemUseCase;
import com.marcosmoreira.domainmodelstudio.application.umlclass.UpdateUmlClassUseCase;
import com.marcosmoreira.domainmodelstudio.application.umlclass.UpdateUmlMemberUseCase;
import com.marcosmoreira.domainmodelstudio.application.umlclass.UpdateUmlModuleUseCase;
import com.marcosmoreira.domainmodelstudio.application.umlclass.UpdateUmlRelationUseCase;
import com.marcosmoreira.domainmodelstudio.application.umlclass.ValidateUmlClassDiagramUseCase;
import com.marcosmoreira.domainmodelstudio.application.umlclass.UmlClassRenderPipelineAudit;
import com.marcosmoreira.domainmodelstudio.application.visual.VisualElementLayoutIds;
import com.marcosmoreira.domainmodelstudio.domain.catalog.DiagramTypeId;
import com.marcosmoreira.domainmodelstudio.domain.diagram.DiagramProject;
import com.marcosmoreira.domainmodelstudio.domain.umlclass.UmlClassDiagramDocument;
import com.marcosmoreira.domainmodelstudio.domain.umlclass.UmlClassDiagramView;
import com.marcosmoreira.domainmodelstudio.domain.umlclass.UmlClassDiagramViewKind;
import com.marcosmoreira.domainmodelstudio.domain.umlclass.UmlClassKind;
import com.marcosmoreira.domainmodelstudio.domain.umlclass.UmlClassNode;
import com.marcosmoreira.domainmodelstudio.domain.umlclass.UmlModuleGroup;
import com.marcosmoreira.domainmodelstudio.domain.umlclass.UmlVisibility;
import java.time.LocalDate;
import java.util.List;
import org.junit.jupiter.api.Test;

class Tanda041MultiProjectBlankCanvasRegressionTest {

    @Test
    void skipsStaleEmptyFirstViewAndOpensFirstRenderableView() {
        UmlClassDiagramViewModel viewModel = newViewModel();
        viewModel.loadProject(project("b", documentWithStaleFirstView("b-class")));

        assertNotNull(viewModel.selectedViewProperty().get());
        assertEquals("resumen-valido", viewModel.selectedViewProperty().get().id());
        assertEquals(List.of("b-class"), viewModel.classes().stream().map(UmlClassNode::id).toList());
        assertTrue(viewModel.currentProject().layouts().activeLayout()
                .nodeFor(VisualElementLayoutIds.umlClass("b-class")).isPresent());
        assertEquals(UmlClassRenderPipelineAudit.Stage.CANVAS, viewModel.lastRenderAudit().stage());
    }

    @Test
    void switchingBetweenProjectsDoesNotReuseEmptyOrStaleVisualState() {
        UmlClassDiagramViewModel viewModel = newViewModel();
        viewModel.loadProject(project("a", documentWithSingleSummary("a-class")));
        assertEquals(List.of("a-class"), viewModel.classes().stream().map(UmlClassNode::id).toList());

        viewModel.loadProject(project("b", documentWithStaleFirstView("b-class")));

        assertEquals(List.of("b-class"), viewModel.classes().stream().map(UmlClassNode::id).toList());
        assertTrue(viewModel.currentProject().layouts().activeLayout()
                .nodeFor(VisualElementLayoutIds.umlClass("b-class")).isPresent());
        assertTrue(viewModel.currentProject().layouts().activeLayout()
                .nodeFor(VisualElementLayoutIds.umlClass("a-class")).isEmpty());
        assertEquals(UmlClassRenderPipelineAudit.Stage.CANVAS, viewModel.lastRenderAudit().stage());
    }

    @Test
    void canvasAdapterCompletesAuditThroughCanvasStage() {
        UmlClassDiagramViewModel viewModel = newViewModel();
        viewModel.loadProject(project("a", documentWithSingleSummary("a-class")));

        UmlClassCanvasAdapter adapter = new UmlClassCanvasAdapter(viewModel);
        assertTrue(adapter.nodes().stream().anyMatch(node -> node.id().equals("uml-class:a-class")));
        assertEquals(UmlClassRenderPipelineAudit.Stage.READY, viewModel.lastRenderAudit().stage());
        assertEquals(1, viewModel.lastRenderAudit().canvasClassCount());
    }

    private static DiagramProject project(String id, UmlClassDiagramDocument document) {
        return DiagramProject.blank(id, "Proyecto " + id, DiagramTypeId.UML_CLASS)
                .withUmlClassDiagram(document);
    }

    private static UmlClassDiagramDocument documentWithSingleSummary(String classId) {
        UmlModuleGroup module = new UmlModuleGroup("mod-" + classId, "Módulo", "mod", "", "");
        UmlClassNode node = node(classId, module.id());
        UmlClassDiagramView summary = new UmlClassDiagramView("resumen", UmlClassDiagramViewKind.SUMMARY,
                "Resumen", "", List.of(), List.of(), List.of(classId), List.of(), "");
        return document(module, node, List.of(summary));
    }

    private static UmlClassDiagramDocument documentWithStaleFirstView(String classId) {
        UmlModuleGroup emptyModule = new UmlModuleGroup("mod-vacio-" + classId, "Módulo vacío", "empty", "", "");
        UmlModuleGroup activeModule = new UmlModuleGroup("mod-" + classId, "Módulo", "mod", "", "");
        UmlClassNode node = node(classId, activeModule.id());
        UmlClassDiagramView stale = new UmlClassDiagramView("vista-obsoleta", UmlClassDiagramViewKind.CUSTOM,
                "Obsoleta", "", List.of(), List.of(emptyModule.id()), List.of(), List.of(), "");
        UmlClassDiagramView valid = new UmlClassDiagramView("resumen-valido", UmlClassDiagramViewKind.SUMMARY,
                "Resumen", "", List.of(), List.of(), List.of(classId), List.of(), "");
        return new UmlClassDiagramDocument("UML", "borrador", LocalDate.of(2026, 7, 4),
                List.of(emptyModule, activeModule), List.of(node), List.of(), List.of(stale, valid), "");
    }

    private static UmlClassDiagramDocument document(
            UmlModuleGroup module,
            UmlClassNode node,
            List<UmlClassDiagramView> views
    ) {
        return new UmlClassDiagramDocument("UML", "borrador", LocalDate.of(2026, 7, 4),
                List.of(module), List.of(node), List.of(), views, "");
    }

    private static UmlClassNode node(String id, String moduleId) {
        return new UmlClassNode(id, moduleId, id, "pkg", UmlClassKind.CLASS,
                UmlVisibility.PUBLIC, "", "", List.of(), "");
    }

    private static UmlClassDiagramViewModel newViewModel() {
        return new UmlClassDiagramViewModel(
                new AddUmlModuleUseCase(),
                new AddUmlClassUseCase(),
                new AddUmlMemberUseCase(),
                new AddUmlRelationUseCase(),
                new UpdateUmlModuleUseCase(),
                new UpdateUmlClassUseCase(),
                new UpdateUmlMemberUseCase(),
                new UpdateUmlRelationUseCase(),
                new RemoveUmlClassDiagramItemUseCase(),
                new ValidateUmlClassDiagramUseCase(),
                ignored -> { }
        );
    }
}
