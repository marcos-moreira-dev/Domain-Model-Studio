package com.marcosmoreira.domainmodelstudio.presentation.statusbar;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertFalse;
import static org.junit.jupiter.api.Assertions.assertTrue;

import org.junit.jupiter.api.Test;

class StatusBarOperationProgressTest {

    @Test
    void operationLifecycleExposesIndeterminateAndMeasuredProgress() {
        StatusBarViewModel viewModel = new StatusBarViewModel();

        viewModel.beginOperation("Preparando grafo…");
        assertTrue(viewModel.operationRunningProperty().get());
        assertEquals(-1.0, viewModel.operationProgressProperty().get());

        viewModel.updateOperation("Renderizando relaciones 50 de 100…", 0.5);
        assertEquals(0.5, viewModel.operationProgressProperty().get());
        assertEquals("Renderizando relaciones 50 de 100…", viewModel.operationMessageProperty().get());

        viewModel.completeOperation("Diagrama listo.");
        assertFalse(viewModel.operationRunningProperty().get());
        assertEquals("Diagrama listo.", viewModel.messageProperty().get());
    }

    @Test
    void measuredProgressIsClampedToValidRange() {
        StatusBarViewModel viewModel = new StatusBarViewModel();

        viewModel.updateOperation("Procesando…", 4.0);
        assertEquals(1.0, viewModel.operationProgressProperty().get());
        viewModel.updateOperation("Procesando…", -3.0);
        assertEquals(0.0, viewModel.operationProgressProperty().get());
    }
}
