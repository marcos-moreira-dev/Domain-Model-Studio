package com.marcosmoreira.domainmodelstudio.presentation.interactivecanvas;

import static org.junit.jupiter.api.Assertions.assertFalse;
import static org.junit.jupiter.api.Assertions.assertTrue;

import org.junit.jupiter.api.Test;

class CanvasConnectorSelectionSyncGuardTest {
    @Test
    void preservesProjectedConnectorOnlyWhileSemanticInspectorSelectionIsUnchanged() {
        CanvasConnectorSelectionSyncGuard guard = new CanvasConnectorSelectionSyncGuard();
        InteractiveCanvasSelection projected = InteractiveCanvasSelection.empty()
                .withSingleConnector("uml-relation:projected-security");

        guard.remember("relation:security");

        assertTrue(guard.preserves("relation:security", projected));
        assertFalse(guard.preserves("relation:users", projected));
        assertFalse(guard.preserves("relation:security", InteractiveCanvasSelection.empty()));
    }
}
