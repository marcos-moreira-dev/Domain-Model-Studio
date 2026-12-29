package com.marcosmoreira.domainmodelstudio.presentation.sidedock;

import static org.junit.jupiter.api.Assertions.assertFalse;
import static org.junit.jupiter.api.Assertions.assertSame;
import static org.junit.jupiter.api.Assertions.assertTrue;

import com.marcosmoreira.domainmodelstudio.domain.catalog.DiagramTypeId;
import com.marcosmoreira.domainmodelstudio.presentation.workspace.WorkspaceKind;
import org.junit.jupiter.api.Test;

class OperationalHelpCatalogToolbarTest {

    @Test
    void addsRealToolbarHelpForTheActiveDiagramType() {
        OperationalHelpProfile base = OperationalHelpCatalog.profile(
                WorkspaceKind.BEHAVIOR_DIAGRAM, "Secuencia", "Mensajes entre participantes");

        OperationalHelpProfile enriched = OperationalHelpCatalog.withToolbarHelp(base, DiagramTypeId.UML_SEQUENCE);

        OperationalHelpSection toolbar = enriched.sections().stream()
                .filter(section -> "Barra de herramientas".equals(section.title()))
                .findFirst()
                .orElseThrow();
        assertFalse(toolbar.items().isEmpty());
        assertTrue(toolbar.items().stream().allMatch(item -> item.contains(" — ")));
        assertTrue(enriched.sections().stream().anyMatch(section -> "Recorrido guiado".equals(section.title())));
    }

    @Test
    void keepsTheProfileUnchangedWhenThereIsNoDiagramType() {
        OperationalHelpProfile base = OperationalHelpCatalog.profile(
                WorkspaceKind.BEHAVIOR_DIAGRAM, "Secuencia", "Mensajes entre participantes");

        assertSame(base, OperationalHelpCatalog.withToolbarHelp(base, null));
    }
}
