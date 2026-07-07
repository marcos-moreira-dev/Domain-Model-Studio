package com.marcosmoreira.domainmodelstudio.application.visual;

import java.util.concurrent.CancellationException;

/** Interrupción cooperativa para cálculos de layout ejecutados en workers cancelables. */
final class VisualLayoutCancellation {
    private VisualLayoutCancellation() { }

    static void check() {
        if (Thread.currentThread().isInterrupted()) {
            throw new CancellationException("Cálculo de layout cancelado.");
        }
    }
}
