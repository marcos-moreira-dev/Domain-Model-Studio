package com.marcosmoreira.domainmodelstudio.application.visual;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertTrue;

import java.util.ArrayList;
import java.util.List;
import org.junit.jupiter.api.Test;

class VisualLayoutProgressTest {

    @Test
    void reportsOnlyInsideTheTrackedCalculation() throws Exception {
        List<VisualLayoutProgress.Update> updates = new ArrayList<>();

        String result = VisualLayoutProgress.track(updates::add, () -> {
            VisualLayoutProgress.report("Enrutando relación 3 de 10…", 0.9);
            return "listo";
        });
        VisualLayoutProgress.report("fuera", 0.5);

        assertEquals("listo", result);
        assertEquals(1, updates.size());
        assertEquals("Enrutando relación 3 de 10…", updates.getFirst().message());
        assertEquals(0.9, updates.getFirst().progress());
    }

    @Test
    void clampsInvalidProgressWithoutLeakingReporter() throws Exception {
        List<VisualLayoutProgress.Update> updates = new ArrayList<>();
        VisualLayoutProgress.track(updates::add, () -> {
            VisualLayoutProgress.report("Completado", 7.0);
            return null;
        });

        assertTrue(updates.getFirst().progress() <= 1.0);
    }
}
