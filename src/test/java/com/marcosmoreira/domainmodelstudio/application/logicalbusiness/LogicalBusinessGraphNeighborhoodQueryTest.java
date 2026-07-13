package com.marcosmoreira.domainmodelstudio.application.logicalbusiness;

import static com.marcosmoreira.domainmodelstudio.domain.logicalbusinessgraph.LogicalBusinessGraphNodeKind.ACTION;
import static com.marcosmoreira.domainmodelstudio.domain.logicalbusinessgraph.LogicalBusinessGraphNodeKind.FLOW;
import static com.marcosmoreira.domainmodelstudio.domain.logicalbusinessgraph.LogicalBusinessGraphNodeKind.MACRO_FLOW;
import static com.marcosmoreira.domainmodelstudio.domain.logicalbusinessgraph.LogicalBusinessGraphNodeKind.REPORT;
import static com.marcosmoreira.domainmodelstudio.domain.logicalbusinessgraph.LogicalBusinessGraphNodeKind.USE_CASE;
import static com.marcosmoreira.domainmodelstudio.domain.logicalbusinessgraph.LogicalBusinessGraphRelationKind.DEPENDS_ON;
import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertFalse;
import static org.junit.jupiter.api.Assertions.assertTrue;

import com.marcosmoreira.domainmodelstudio.domain.logicalbusinessgraph.LogicalBusinessGraphDocument;
import com.marcosmoreira.domainmodelstudio.domain.logicalbusinessgraph.LogicalBusinessGraphEdge;
import com.marcosmoreira.domainmodelstudio.domain.logicalbusinessgraph.LogicalBusinessGraphNode;
import java.time.LocalDate;
import java.util.List;
import org.junit.jupiter.api.Test;

class LogicalBusinessGraphNeighborhoodQueryTest {

    @Test void returnsIncomingAndOutgoingNeighborsButNotSecondHopNodes() {
        LogicalBusinessGraphDocument document = new LogicalBusinessGraphDocument(
                "Prueba", "v1", LocalDate.now(),
                List.of(
                        LogicalBusinessGraphNode.of("MF-001", MACRO_FLOW, "Macro"),
                        LogicalBusinessGraphNode.of("FL-001", FLOW, "Flujo"),
                        LogicalBusinessGraphNode.of("CU-001", USE_CASE, "Caso"),
                        LogicalBusinessGraphNode.of("ACC-001", ACTION, "Acción"),
                        LogicalBusinessGraphNode.of("REP-001", REPORT, "Reporte a dos saltos")),
                List.of(
                        LogicalBusinessGraphEdge.of("e1", "MF-001", DEPENDS_ON, "FL-001"),
                        LogicalBusinessGraphEdge.of("e2", "FL-001", DEPENDS_ON, "CU-001"),
                        LogicalBusinessGraphEdge.of("e3", "ACC-001", DEPENDS_ON, "FL-001"),
                        LogicalBusinessGraphEdge.of("e4", "CU-001", DEPENDS_ON, "REP-001")), "");

        var result = new LogicalBusinessGraphNeighborhoodQuery().find(document, "fl-001");

        assertEquals("FL-001", result.focusCode());
        assertEquals(java.util.Set.of("MF-001", "FL-001", "CU-001", "ACC-001"), result.nodeCodes());
        assertEquals(java.util.Set.of("e1", "e2", "e3"), result.edgeIds());
        assertTrue(result.adjacent("CU-001"));
        assertFalse(result.adjacent("FL-001"));
        assertFalse(result.nodeCodes().contains("REP-001"));
        assertFalse(result.edgeIds().contains("e4"));
    }

    @Test void unknownSelectionProducesNoFocus() {
        var result = new LogicalBusinessGraphNeighborhoodQuery().find(LogicalBusinessGraphDocument.blank("Vacío"), "CU-404");
        assertFalse(result.available());
    }
}
