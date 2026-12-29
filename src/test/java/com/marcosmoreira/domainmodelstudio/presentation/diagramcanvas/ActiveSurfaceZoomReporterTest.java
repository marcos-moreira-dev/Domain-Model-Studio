package com.marcosmoreira.domainmodelstudio.presentation.diagramcanvas;

import static org.junit.jupiter.api.Assertions.assertEquals;

import org.junit.jupiter.api.Test;

class ActiveSurfaceZoomReporterTest {

    @Test
    void subscribersReceiveZoomUpdates() {
        double[] received = {-1.0};
        ActiveSurfaceZoomReporter.subscribe(zoom -> received[0] = zoom);

        ActiveSurfaceZoomReporter.report(1.5);

        assertEquals(1.5, received[0]);
    }

    @Test
    void duplicateSubscriptionsAreIgnored() {
        double[] counter = {0.0};
        java.util.function.DoubleConsumer listener = zoom -> counter[0] = counter[0] + 1.0;
        ActiveSurfaceZoomReporter.subscribe(listener);
        ActiveSurfaceZoomReporter.subscribe(listener);

        ActiveSurfaceZoomReporter.report(1.0);

        assertEquals(1.0, counter[0]);
    }
}
