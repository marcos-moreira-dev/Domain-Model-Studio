package com.marcosmoreira.domainmodelstudio.presentation.behavior;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertTrue;

import com.marcosmoreira.domainmodelstudio.application.behavior.AddBehaviorEdgeUseCase;
import com.marcosmoreira.domainmodelstudio.application.behavior.AddBehaviorNodeUseCase;
import com.marcosmoreira.domainmodelstudio.application.behavior.RemoveBehaviorItemUseCase;
import com.marcosmoreira.domainmodelstudio.application.behavior.UpdateBehaviorEdgeUseCase;
import com.marcosmoreira.domainmodelstudio.application.behavior.UpdateBehaviorNodeUseCase;
import com.marcosmoreira.domainmodelstudio.application.behavior.ValidateBehaviorDiagramUseCase;
import com.marcosmoreira.domainmodelstudio.domain.behavior.BehaviorDiagramDocument;
import com.marcosmoreira.domainmodelstudio.domain.behavior.BehaviorDiagramKind;
import com.marcosmoreira.domainmodelstudio.domain.behavior.BehaviorNode;
import com.marcosmoreira.domainmodelstudio.domain.diagram.DiagramProject;
import java.time.LocalDate;
import java.util.List;
import org.junit.jupiter.api.Test;

/** Regresión del contrato: seleccionar y mover no son dos gestos distintos. */
class BehaviorFirstGestureMoveContractTest {

    private static final List<BehaviorDiagramKind> DRAGGABLE_KINDS = List.of(
            BehaviorDiagramKind.BPMN_BASIC,
            BehaviorDiagramKind.OPERATIONAL_FLOW,
            BehaviorDiagramKind.UML_USE_CASE,
            BehaviorDiagramKind.UML_ACTIVITY,
            BehaviorDiagramKind.UML_STATE
    );

    @Test
    void initiallyUnselectedNodeShouldMoveAfterFirstSelectionForEveryBehaviorCanvas() {
        for (BehaviorDiagramKind kind : DRAGGABLE_KINDS) {
            BehaviorDiagramViewModel viewModel = viewModel();
            viewModel.loadProject(project(kind));
            viewModel.clearPropertySelection();
            BehaviorCanvasAdapter adapter = new BehaviorCanvasAdapter(viewModel);
            String nodeId = BehaviorCanvasAdapter.nodeLayoutId("node-1");
            var before = adapter.layoutForNode(nodeId).orElseThrow();

            assertTrue(adapter.selection().isEmpty(), kind + " debe comenzar sin selección");
            adapter.selectNode(nodeId, false);
            adapter.moveSelectedNodesBy(37.0, 19.0);

            var after = adapter.layoutForNode(nodeId).orElseThrow();
            assertEquals(before.x() + 37.0, after.x(), 0.001, kind.toString());
            assertEquals(before.y() + 19.0, after.y(), 0.001, kind.toString());
        }
    }

    private static BehaviorDiagramViewModel viewModel() {
        return new BehaviorDiagramViewModel(
                new AddBehaviorNodeUseCase(),
                new AddBehaviorEdgeUseCase(),
                new UpdateBehaviorNodeUseCase(),
                new UpdateBehaviorEdgeUseCase(),
                new RemoveBehaviorItemUseCase(),
                new ValidateBehaviorDiagramUseCase(),
                ignored -> { }
        );
    }

    private static DiagramProject project(BehaviorDiagramKind kind) {
        BehaviorNode node = new BehaviorNode(
                "node-1", kind.defaultNodeKind(), "Nodo arrastrable", "", "", "", 0);
        BehaviorDiagramDocument document = new BehaviorDiagramDocument(
                "Prueba", "borrador", LocalDate.of(2026, 7, 12), kind, List.of(node), List.of(), "");
        return DiagramProject.blank("drag-" + kind.name().toLowerCase(), kind.displayName(), kind.diagramTypeId())
                .withBehaviorDiagram(document);
    }
}
