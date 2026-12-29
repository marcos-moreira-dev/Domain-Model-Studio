package com.marcosmoreira.domainmodelstudio.presentation.shell;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertNull;

import com.marcosmoreira.domainmodelstudio.domain.catalog.DiagramTypeId;
import com.marcosmoreira.domainmodelstudio.presentation.statusbar.StatusBarViewModel;
import org.junit.jupiter.api.Test;

class EditorTabViewStateTypeTest {

    @Test
    void projectTabRemembersItsDiagramTypeAndKeepsItAcrossUpdates() {
        MainShellState state = new MainShellState(new StatusBarViewModel());

        state.addProjectTab("tab-1", "Actividad", false, DiagramTypeId.UML_ACTIVITY);
        state.updateProjectTab("tab-1", "Actividad editada", true);

        EditorTabViewState tab = state.editorTabs().stream()
                .filter(candidate -> "tab-1".equals(candidate.id()))
                .findFirst()
                .orElseThrow();
        assertEquals(DiagramTypeId.UML_ACTIVITY, tab.diagramTypeId());
    }

    @Test
    void legacyTabConstructorLeavesTheTypeEmpty() {
        EditorTabViewState tab = new EditorTabViewState("tab-2", "Título", true, false, false);

        assertNull(tab.diagramTypeId());
    }
}
