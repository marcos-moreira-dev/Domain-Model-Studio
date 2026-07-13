package com.marcosmoreira.domainmodelstudio.application.visual;

import static com.marcosmoreira.domainmodelstudio.domain.logicalbusinessgraph.LogicalBusinessGraphNodeKind.*;
import static com.marcosmoreira.domainmodelstudio.domain.logicalbusinessgraph.LogicalBusinessGraphRelationKind.*;
import static org.junit.jupiter.api.Assertions.*;

import com.marcosmoreira.domainmodelstudio.domain.logicalbusinessgraph.LogicalBusinessGraphDocument;
import com.marcosmoreira.domainmodelstudio.domain.logicalbusinessgraph.LogicalBusinessGraphEdge;
import com.marcosmoreira.domainmodelstudio.domain.logicalbusinessgraph.LogicalBusinessGraphNode;
import java.time.LocalDate;
import java.util.List;
import java.util.Set;
import org.junit.jupiter.api.Test;

class LogicalBusinessGraphIslandPartitionerTest {

    @Test void macroFlowDoesNotCollapseIndependentFlowsIntoOneSuperComponent() {
        var islands = new LogicalBusinessGraphIslandPartitioner().partition(twoFlowDocument());

        assertEquals(3, islands.size());
        assertEquals(Set.of("MF-001"), island(islands, "panorama"));
        assertEquals(Set.of("FL-001", "CU-001", "ACC-001", "ENT-001"), island(islands, "flujo:FL-001"));
        assertEquals(Set.of("FL-002", "CU-002", "ACC-002"), island(islands, "flujo:FL-002"));
    }

    @Test void partitionIsDeterministicEvenWhenASharedNodeIsEquidistant() {
        var partitioner = new LogicalBusinessGraphIslandPartitioner();
        assertEquals(partitioner.partition(twoFlowDocument()), partitioner.partition(twoFlowDocument()));
        assertTrue(island(partitioner.partition(twoFlowDocument()), "flujo:FL-001").contains("ENT-001"));
    }

    private static Set<String> island(List<LogicalBusinessGraphIslandPartitioner.Island> islands, String id) {
        return islands.stream().filter(item -> item.id().equals(id)).findFirst().orElseThrow().nodeIds();
    }

    static LogicalBusinessGraphDocument twoFlowDocument() {
        return new LogicalBusinessGraphDocument("Ventas", "v1", LocalDate.now(), List.of(
                LogicalBusinessGraphNode.of("MF-001", MACRO_FLOW, "Operación comercial"),
                LogicalBusinessGraphNode.of("FL-001", FLOW, "Registrar venta"),
                LogicalBusinessGraphNode.of("CU-001", USE_CASE, "Vender"),
                LogicalBusinessGraphNode.of("ACC-001", ACTION, "Confirmar venta"),
                LogicalBusinessGraphNode.of("FL-002", FLOW, "Registrar cliente"),
                LogicalBusinessGraphNode.of("CU-002", USE_CASE, "Crear cliente"),
                LogicalBusinessGraphNode.of("ACC-002", ACTION, "Guardar cliente"),
                LogicalBusinessGraphNode.of("ENT-001", ENTITY, "Cliente")), List.of(
                LogicalBusinessGraphEdge.of("e1", "MF-001", CONTAINS, "FL-001"),
                LogicalBusinessGraphEdge.of("e2", "MF-001", CONTAINS, "FL-002"),
                LogicalBusinessGraphEdge.of("e3", "FL-001", USES, "CU-001"),
                LogicalBusinessGraphEdge.of("e4", "CU-001", EXECUTES, "ACC-001"),
                LogicalBusinessGraphEdge.of("e5", "FL-002", USES, "CU-002"),
                LogicalBusinessGraphEdge.of("e6", "CU-002", EXECUTES, "ACC-002"),
                LogicalBusinessGraphEdge.of("e7", "ACC-001", CONSULTS, "ENT-001"),
                LogicalBusinessGraphEdge.of("e8", "ACC-002", CONSULTS, "ENT-001")), "");
    }
}
