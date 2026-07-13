package com.marcosmoreira.domainmodelstudio.application.visual;

import static org.junit.jupiter.api.Assertions.*;
import com.marcosmoreira.domainmodelstudio.domain.catalog.DiagramTypeId;
import com.marcosmoreira.domainmodelstudio.domain.diagram.DiagramProject;
import com.marcosmoreira.domainmodelstudio.domain.logicalbusinessgraph.*;
import com.marcosmoreira.domainmodelstudio.domain.modulemap.*;
import java.time.LocalDate;
import java.util.ArrayList;
import java.util.List;
import org.junit.jupiter.api.Test;

class WorkspaceLayoutReadabilityRegressionTest {
    @Test void manyRootModulesWrapIntoAReadableGrid() {
        List<ModuleNode> modules = new ArrayList<>();
        for (int index = 0; index < 8; index++) modules.add(ModuleNode.root("m" + index, "Módulo " + index));
        ModuleMapDocument document = new ModuleMapDocument("demo", "borrador", LocalDate.now(), modules, List.of(), "");
        DiagramProject project = DiagramProject.blank("map", "Mapa", DiagramTypeId.ADMIN_MODULE_MAP).withModuleMap(document);

        DiagramProject regenerated = new VisualLayoutService().regenerateVisualLayout(project);
        var roots = modules.stream().map(module -> regenerated.layouts().activeLayout()
                .nodeFor(VisualElementLayoutIds.module(module.id())).orElseThrow()).toList();

        assertTrue(roots.stream().mapToDouble(item -> item.y()).distinct().count() >= 2);
        assertTrue(roots.stream().mapToDouble(item -> item.x()).distinct().count() >= 2);
        assertTrue(roots.stream().mapToDouble(item -> item.x()).max().orElseThrow() < 2_500.0);
    }

    @Test void logicalGraphKeepsBarycentricOrderingAndSeparatesFlowIslands() {
        var mf1 = LogicalBusinessGraphNode.of("MF-001", LogicalBusinessGraphNodeKind.MACRO_FLOW, "Uno");
        var mf2 = LogicalBusinessGraphNode.of("MF-002", LogicalBusinessGraphNodeKind.MACRO_FLOW, "Dos");
        var fl1 = LogicalBusinessGraphNode.of("FL-001", LogicalBusinessGraphNodeKind.FLOW, "Flujo uno");
        var fl2 = LogicalBusinessGraphNode.of("FL-002", LogicalBusinessGraphNodeKind.FLOW, "Flujo dos");
        var document = new LogicalBusinessGraphDocument("demo", "v1", LocalDate.now(),
                List.of(mf1, mf2, fl1, fl2), List.of(
                        LogicalBusinessGraphEdge.of("e1", mf2.code(), LogicalBusinessGraphRelationKind.DEPENDS_ON, fl1.code()),
                        LogicalBusinessGraphEdge.of("e2", mf1.code(), LogicalBusinessGraphRelationKind.DEPENDS_ON, fl2.code())), "");
        List<VisualNodeReference> refs = new LogicalBusinessGraphLayoutPolicy().visualReferences(document, 0);
        List<String> flowOrder = refs.stream().map(ref -> ref.layoutId().value())
                .filter(id -> id.contains(":FL-")).toList();
        var positions = new DefaultVisualLayoutGenerator().positionsFor(refs);

        assertTrue(flowOrder.getFirst().endsWith("FL-002"));
        var firstFlow = positions.get(VisualElementLayoutIds.logicalBusinessGraphNode("FL-001"));
        var secondFlow = positions.get(VisualElementLayoutIds.logicalBusinessGraphNode("FL-002"));
        double islandGap = Math.hypot(firstFlow.x() - secondFlow.x(), firstFlow.y() - secondFlow.y());
        assertTrue(islandGap >= 400.0,
                "Los flujos independientes deben ocupar islas separadas sin imponer distancia artificial al panorama.");
    }
}
