package com.marcosmoreira.domainmodelstudio.application.visual;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertTrue;

import com.marcosmoreira.domainmodelstudio.domain.behavior.BehaviorDiagramDocument;
import com.marcosmoreira.domainmodelstudio.domain.behavior.BehaviorDiagramKind;
import com.marcosmoreira.domainmodelstudio.domain.behavior.BehaviorEdge;
import com.marcosmoreira.domainmodelstudio.domain.behavior.BehaviorEdgeKind;
import com.marcosmoreira.domainmodelstudio.domain.behavior.BehaviorNode;
import com.marcosmoreira.domainmodelstudio.domain.behavior.BehaviorNodeKind;
import java.time.LocalDate;
import java.util.List;
import org.junit.jupiter.api.Test;

class SequenceTimelineProfessionalSpacingTest {

    private final SequenceTimelineLayoutPolicy policy = new SequenceTimelineLayoutPolicy();

    @Test
    void visualEdgeIdPrefixesDoNotCollapseMessagesIntoOneHorizontalRow() {
        BehaviorDiagramDocument document = document();

        double first = policy.messageY(document, "behavior-edge:relacion_1");
        double second = policy.messageY(document, "behavior-edge:relacion_2");
        double third = policy.messageY(document, "behavior-edge:relacion_3");

        assertEquals(SequenceTimelineLayoutPolicy.MESSAGE_START_Y, first);
        assertEquals(SequenceTimelineLayoutPolicy.MESSAGE_ROW_GAP, second - first);
        assertEquals(SequenceTimelineLayoutPolicy.MESSAGE_ROW_GAP, third - second);
    }


    @Test
    void longMessageLabelsReserveAdditionalVerticalSpace() {
        BehaviorDiagramDocument document = new BehaviorDiagramDocument("Secuencia", "borrador", LocalDate.now(), BehaviorDiagramKind.UML_SEQUENCE,
                List.of(participant("usuario"), participant("api"), participant("db")),
                List.of(
                        new BehaviorEdge("relacion_1", "usuario", "api", BehaviorEdgeKind.MESSAGE,
                                "envia solicitud con credenciales, contexto del puesto y metadatos de sesión para auditoría completa", "", ""),
                        new BehaviorEdge("relacion_2", "api", "db", BehaviorEdgeKind.MESSAGE, "consulta", "", "")
                ), "");

        double first = policy.messageY(document, "behavior-edge:relacion_1");
        double second = policy.messageY(document, "behavior-edge:relacion_2");

        assertTrue(second - first > SequenceTimelineLayoutPolicy.MESSAGE_ROW_GAP);
    }

    @Test
    void repeatedVisualPrefixesStillResolveTemporalIndex() {
        BehaviorDiagramDocument document = document();

        assertEquals(
                SequenceTimelineLayoutPolicy.MESSAGE_START_Y + SequenceTimelineLayoutPolicy.MESSAGE_ROW_GAP,
                policy.messageY(document, "behavior-edge:behavior-edge:relacion_2"));
    }

    @Test
    void unknownVisualEdgeWithTrailingNumberGetsSafeTemporalFallback() {
        BehaviorDiagramDocument document = document();

        assertTrue(policy.messageY(document, "edge-temporal-7") > policy.messageY(document, "edge-temporal-1"));
        assertEquals(7, policy.messageNumber(document, "edge-temporal-7"));
    }

    private static BehaviorDiagramDocument document() {
        return new BehaviorDiagramDocument("Secuencia", "borrador", LocalDate.now(), BehaviorDiagramKind.UML_SEQUENCE,
                List.of(participant("usuario"), participant("api"), participant("db")),
                List.of(
                        new BehaviorEdge("relacion_1", "usuario", "api", BehaviorEdgeKind.MESSAGE, "solicita", "", ""),
                        new BehaviorEdge("relacion_2", "api", "db", BehaviorEdgeKind.MESSAGE, "consulta", "", ""),
                        new BehaviorEdge("relacion_3", "db", "api", BehaviorEdgeKind.RETURN_MESSAGE, "devuelve", "", "")
                ), "");
    }

    private static BehaviorNode participant(String id) {
        return new BehaviorNode(id, BehaviorNodeKind.PARTICIPANT, id, "", "", "", 0);
    }
}
