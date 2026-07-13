package com.marcosmoreira.domainmodelstudio.presentation.interactivecanvas;

import java.util.Objects;
import java.util.function.Consumer;

/** Traduce métricas transversales a mensajes sobrios y limita la frecuencia del status bar. */
public final class CanvasRenderStatusReporter implements Consumer<CanvasRenderMetricsSnapshot> {

    private static final long MIN_UPDATE_NANOS = 100_000_000L;
    private final Consumer<String> statusConsumer;
    private long lastUpdateNanos;
    private String lastMessage = "";

    public CanvasRenderStatusReporter(Consumer<String> statusConsumer) {
        this.statusConsumer = Objects.requireNonNull(statusConsumer, "statusConsumer");
    }

    @Override
    public void accept(CanvasRenderMetricsSnapshot snapshot) {
        CanvasRenderMetricsSnapshot safe = snapshot == null ? CanvasRenderMetricsSnapshot.empty() : snapshot;
        String message = messageFor(safe);
        long now = System.nanoTime();
        if (!safe.complete() && message.equals(lastMessage)) return;
        if (!safe.complete() && lastUpdateNanos > 0 && now - lastUpdateNanos < MIN_UPDATE_NANOS) return;
        lastUpdateNanos = now;
        lastMessage = message;
        statusConsumer.accept(message);
    }

    static String messageFor(CanvasRenderMetricsSnapshot snapshot) {
        if (snapshot.materializedNodeCount() == 0 && snapshot.materializedConnectorCount() == 0
                && snapshot.fullNodeCount() + snapshot.fullConnectorCount() > 0) {
            return "Preparando diagrama: " + snapshot.fullNodeCount() + " nodos y "
                    + snapshot.fullConnectorCount() + " relaciones…";
        }
        if (snapshot.processedNodeCount() < snapshot.materializedNodeCount()) {
            return "Renderizando nodos " + snapshot.processedNodeCount() + "/"
                    + snapshot.materializedNodeCount() + " · relaciones "
                    + snapshot.processedConnectorCount() + "/" + snapshot.materializedConnectorCount();
        }
        if (snapshot.processedConnectorCount() < snapshot.materializedConnectorCount()) {
            return "Renderizando relaciones " + snapshot.processedConnectorCount() + "/"
                    + snapshot.materializedConnectorCount();
        }
        return "Diagrama listo: " + snapshot.materializedNodeCount() + " nodos y "
                + snapshot.materializedConnectorCount() + " relaciones.";
    }
}
