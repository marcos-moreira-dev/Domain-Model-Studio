package com.marcosmoreira.domainmodelstudio.presentation.sidedock;

import static org.junit.jupiter.api.Assertions.assertTrue;

import com.marcosmoreira.domainmodelstudio.application.theory.DefaultTheoryCatalog;
import com.marcosmoreira.domainmodelstudio.domain.catalog.DiagramTypeId;
import java.util.List;
import org.junit.jupiter.api.Test;

class OperationalHelpFigureCoverageTest {

    @Test
    void everyDiagramTypeWithTheoryTopicExposesAtLeastOneAnnotatedFigure() {
        DefaultTheoryCatalog catalog = new DefaultTheoryCatalog();
        List<DiagramTypeId> allTypes = List.of(
                DiagramTypeId.CONCEPTUAL_MODEL,
                DiagramTypeId.DATA_DICTIONARY,
                DiagramTypeId.BPMN_BASIC,
                DiagramTypeId.OPERATIONAL_FLOW,
                DiagramTypeId.C4_CONTEXT,
                DiagramTypeId.C4_CONTAINERS,
                DiagramTypeId.TECHNICAL_DEPLOYMENT,
                DiagramTypeId.UML_USE_CASE,
                DiagramTypeId.UML_CLASS,
                DiagramTypeId.UML_ACTIVITY,
                DiagramTypeId.UML_SEQUENCE,
                DiagramTypeId.UML_STATE,
                DiagramTypeId.ADMIN_MODULE_MAP,
                DiagramTypeId.ROLES_PERMISSIONS_MAP,
                DiagramTypeId.SCREEN_FLOW,
                DiagramTypeId.ADMIN_WIREFRAMES,
                DiagramTypeId.FREE_GRAPH,
                DiagramTypeId.LOGICAL_BUSINESS_INTAKE,
                DiagramTypeId.LOGICAL_BUSINESS_GRAPH);

        for (DiagramTypeId type : allTypes) {
            boolean hasFigure = catalog.findByDiagramType(type)
                    .flatMap(topic -> topic.sections().stream()
                            .flatMap(section -> section.figures().stream())
                            .findFirst())
                    .isPresent();
            assertTrue(hasFigure, "El tipo " + type.value() + " debería exponer una figura anotada.");
        }
    }
}
