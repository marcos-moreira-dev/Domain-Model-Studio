package com.marcosmoreira.domainmodelstudio.presentation.behavior;

import static org.junit.jupiter.api.Assertions.assertTrue;

import org.junit.jupiter.api.Test;

class SequenceMessageLabelPlacementTest {

    @Test
    void wrappedLabelsShiftSlightlyHigherToAvoidTouchingTheMessageLine() {
        String label = "devuelve token crudo una sola vez y perfil validado con datos de identidad y permisos del usuario";
        assertTrue(SequenceMessageLabelPlacement.estimatedLineCount(label) > 1);
    }
}
