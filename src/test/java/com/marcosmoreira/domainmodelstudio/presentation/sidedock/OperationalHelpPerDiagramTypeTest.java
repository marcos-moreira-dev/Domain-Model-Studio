package com.marcosmoreira.domainmodelstudio.presentation.sidedock;

import static org.junit.jupiter.api.Assertions.assertFalse;
import static org.junit.jupiter.api.Assertions.assertTrue;

import com.marcosmoreira.domainmodelstudio.domain.catalog.DiagramTypeId;
import com.marcosmoreira.domainmodelstudio.presentation.workspace.WorkspaceKind;
import java.util.List;
import org.junit.jupiter.api.Test;

class OperationalHelpPerDiagramTypeTest {

    private static List<String> titles(WorkspaceKind kind, DiagramTypeId type) {
        OperationalHelpProfile profile = OperationalHelpCatalog.withToolbarHelp(
                OperationalHelpCatalog.profile(kind, type, "Título", "Subtítulo"), type);
        return profile.sections().stream().map(OperationalHelpSection::title).toList();
    }

    @Test
    void behaviorHelpOnlyShowsTheActiveDiagramTypeSheet() {
        List<String> sequence = titles(WorkspaceKind.BEHAVIOR_DIAGRAM, DiagramTypeId.UML_SEQUENCE);

        assertTrue(sequence.contains("UML secuencia"));
        assertFalse(sequence.contains("UML actividad"));
        assertFalse(sequence.contains("UML estados"));
        assertFalse(sequence.contains("UML casos de uso"));
        assertFalse(sequence.contains("BPMN básico y flujo operativo"));
    }

    @Test
    void operationalFlowDoesNotShowTheOtherBehaviorTypeSheets() {
        List<String> flow = titles(WorkspaceKind.BEHAVIOR_DIAGRAM, DiagramTypeId.OPERATIONAL_FLOW);

        assertTrue(flow.contains("BPMN básico y flujo operativo"));
        assertFalse(flow.contains("UML actividad"));
        assertFalse(flow.contains("UML secuencia"));
        assertFalse(flow.contains("UML estados"));
        assertFalse(flow.contains("UML casos de uso"));
    }

    @Test
    void architectureHelpOnlyShowsTheActiveDiagramTypeSheet() {
        List<String> context = titles(WorkspaceKind.ARCHITECTURE_DIAGRAM, DiagramTypeId.C4_CONTEXT);
        List<String> containers = titles(WorkspaceKind.ARCHITECTURE_DIAGRAM, DiagramTypeId.C4_CONTAINERS);
        List<String> deployment = titles(WorkspaceKind.ARCHITECTURE_DIAGRAM, DiagramTypeId.TECHNICAL_DEPLOYMENT);

        assertTrue(context.contains("C4 contexto"));
        assertFalse(context.contains("C4 contenedores"));
        assertFalse(context.contains("Despliegue técnico"));
        assertTrue(containers.contains("C4 contenedores"));
        assertFalse(containers.contains("C4 contexto"));
        assertFalse(containers.contains("Despliegue técnico"));
        assertTrue(deployment.contains("Despliegue técnico"));
        assertFalse(deployment.contains("C4 contexto"));
        assertFalse(deployment.contains("C4 contenedores"));
    }

    @Test
    void withoutDiagramTypeKeepsTheWholeFamilyProfile() {
        List<String> withoutType = titles(WorkspaceKind.BEHAVIOR_DIAGRAM, null);

        assertTrue(withoutType.contains("UML secuencia"));
        assertTrue(withoutType.contains("UML actividad"));
        assertTrue(withoutType.contains("UML casos de uso"));
    }
}
