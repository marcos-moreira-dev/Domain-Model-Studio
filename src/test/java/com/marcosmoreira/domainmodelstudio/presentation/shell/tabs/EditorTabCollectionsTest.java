package com.marcosmoreira.domainmodelstudio.presentation.shell.tabs;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertFalse;
import static org.junit.jupiter.api.Assertions.assertTrue;

import com.marcosmoreira.domainmodelstudio.domain.catalog.DiagramTypeId;
import com.marcosmoreira.domainmodelstudio.presentation.shell.EditorTabViewState;
import java.util.List;
import java.util.function.Function;
import org.junit.jupiter.api.Test;

class EditorTabCollectionsTest {

    private static final Function<DiagramTypeId, String> NAMES = type -> switch (type.value()) {
        case "uml-activity" -> "UML Actividad";
        case "uml-class" -> "UML Clases";
        default -> type.value();
    };

    @Test
    void multipleTypesGroupTheirInstancesWhileSingleTypesStayAsPlainTabs() {
        List<EditorTabViewState> tabs = List.of(
                new EditorTabViewState("home", "Pantalla de inicio", false, true, false),
                new EditorTabViewState("a1", "Actividad de abono", true, false, false, DiagramTypeId.UML_ACTIVITY),
                new EditorTabViewState("c1", "Clases del dominio", true, false, false, DiagramTypeId.UML_CLASS),
                new EditorTabViewState("a2", "Actividad de devolución", true, false, true, DiagramTypeId.UML_ACTIVITY),
                new EditorTabViewState("m1", "Modelo conceptual", true, false, false, DiagramTypeId.CONCEPTUAL_MODEL),
                new EditorTabViewState("legacy", "Proyecto antiguo", true, false, false)
        );

        List<EditorTabCollections.TabCollection> groups = EditorTabCollections.group(tabs, NAMES);

        assertEquals(5, groups.size());
        EditorTabCollections.TabCollection activity = groups.get(1);
        assertEquals("type:uml-activity", activity.key());
        assertEquals("UML Actividad", activity.title());
        assertTrue(activity.multiple());
        assertEquals(List.of("a1", "a2"), activity.tabs().stream().map(EditorTabViewState::id).toList());
        assertEquals("UML Clases", groups.get(2).title());
        assertEquals(1, groups.get(2).tabs().size());
        assertEquals("tab:m1", groups.get(3).key());
        assertFalse(groups.get(3).multiple());
        assertFalse(groups.get(4).multiple());
    }

    @Test
    void displayNamesMatchTheCatalog() {
        assertEquals("UML Actividad", EditorTabCollections.displayName(DiagramTypeId.UML_ACTIVITY));
        assertEquals("BPMN básico", EditorTabCollections.displayName(DiagramTypeId.BPMN_BASIC));
        assertEquals("Grafo lógico del negocio",
                EditorTabCollections.displayName(DiagramTypeId.LOGICAL_BUSINESS_GRAPH));
    }
}
