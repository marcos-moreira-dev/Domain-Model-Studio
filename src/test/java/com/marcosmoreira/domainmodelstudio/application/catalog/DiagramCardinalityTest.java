package com.marcosmoreira.domainmodelstudio.application.catalog;

import static com.marcosmoreira.domainmodelstudio.application.catalog.DiagramCardinality.Cardinality.MULTIPLE;
import static com.marcosmoreira.domainmodelstudio.application.catalog.DiagramCardinality.Cardinality.SINGLE;
import static org.junit.jupiter.api.Assertions.assertEquals;

import com.marcosmoreira.domainmodelstudio.domain.catalog.DiagramTypeId;
import org.junit.jupiter.api.Test;

class DiagramCardinalityTest {

    @Test
    void multiInstanceTypes() {
        assertEquals(MULTIPLE, DiagramCardinality.cardinality(DiagramTypeId.UML_SEQUENCE));
        assertEquals(MULTIPLE, DiagramCardinality.cardinality(DiagramTypeId.UML_ACTIVITY));
        assertEquals(MULTIPLE, DiagramCardinality.cardinality(DiagramTypeId.UML_STATE));
        assertEquals(MULTIPLE, DiagramCardinality.cardinality(DiagramTypeId.BPMN_BASIC));
    }

    @Test
    void singleInstanceTypes() {
        assertEquals(SINGLE, DiagramCardinality.cardinality(DiagramTypeId.CONCEPTUAL_MODEL));
        assertEquals(SINGLE, DiagramCardinality.cardinality(DiagramTypeId.LOGICAL_BUSINESS_GRAPH));
        assertEquals(SINGLE, DiagramCardinality.cardinality(DiagramTypeId.C4_CONTEXT));
    }
}
