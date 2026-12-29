package com.marcosmoreira.domainmodelstudio.application.theory;

import static com.marcosmoreira.domainmodelstudio.application.theory.DiagramTheoryClassification.Category.DMS_ADAPTATION;
import static com.marcosmoreira.domainmodelstudio.application.theory.DiagramTheoryClassification.Category.DMS_PROPRIETARY;
import static com.marcosmoreira.domainmodelstudio.application.theory.DiagramTheoryClassification.Category.STANDARD;
import static org.junit.jupiter.api.Assertions.assertEquals;

import com.marcosmoreira.domainmodelstudio.domain.catalog.DiagramTypeId;
import org.junit.jupiter.api.Test;

class DiagramTheoryClassificationTest {

    @Test
    void classifiesStandards() {
        assertEquals(STANDARD, DiagramTheoryClassification.category(DiagramTypeId.UML_USE_CASE));
        assertEquals(STANDARD, DiagramTheoryClassification.category(DiagramTypeId.UML_SEQUENCE));
        assertEquals(STANDARD, DiagramTheoryClassification.category(DiagramTypeId.BPMN_BASIC));
        assertEquals(STANDARD, DiagramTheoryClassification.category(DiagramTypeId.C4_CONTEXT));
    }

    @Test
    void classifiesDmsAdaptations() {
        assertEquals(DMS_ADAPTATION, DiagramTheoryClassification.category(DiagramTypeId.CONCEPTUAL_MODEL));
        assertEquals(DMS_ADAPTATION, DiagramTheoryClassification.category(DiagramTypeId.ADMIN_MODULE_MAP));
        assertEquals(DMS_ADAPTATION, DiagramTheoryClassification.category(DiagramTypeId.OPERATIONAL_FLOW));
    }

    @Test
    void classifiesDmsProprietary() {
        assertEquals(DMS_PROPRIETARY, DiagramTheoryClassification.category(DiagramTypeId.LOGICAL_BUSINESS_INTAKE));
        assertEquals(DMS_PROPRIETARY, DiagramTheoryClassification.category(DiagramTypeId.LOGICAL_BUSINESS_GRAPH));
        assertEquals(DMS_PROPRIETARY, DiagramTheoryClassification.category(DiagramTypeId.DATA_DICTIONARY));
    }

    @Test
    void theoryTopicsExposeTheirCategory() {
        assertEquals(STANDARD, TheoryTopicId.UML_SEQUENCE.category());
        assertEquals(STANDARD, TheoryTopicId.BPMN_BASIC.category());
        assertEquals(DMS_ADAPTATION, TheoryTopicId.CONCEPTUAL_MODEL.category());
        assertEquals(DMS_PROPRIETARY, TheoryTopicId.LOGICAL_BUSINESS_GRAPH.category());
    }

    @Test
    void standardReferencesMatchTheSourceStandard() {
        assertEquals("OMG UML 2.5.1", DiagramTheoryClassification.standardReference(DiagramTypeId.UML_SEQUENCE));
        assertEquals("OMG BPMN 2.0", DiagramTheoryClassification.standardReference(DiagramTypeId.BPMN_BASIC));
        assertEquals("C4 Model (Simon Brown)", DiagramTheoryClassification.standardReference(DiagramTypeId.C4_CONTEXT));
        assertEquals("", DiagramTheoryClassification.standardReference(DiagramTypeId.CONCEPTUAL_MODEL));
    }
}
