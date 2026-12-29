package com.marcosmoreira.domainmodelstudio.presentation.diagramcanvas;

import java.util.List;
import java.util.concurrent.CopyOnWriteArrayList;
import java.util.function.DoubleConsumer;

/**
 * Publica los cambios de zoom de las superficies especializadas para que la barra de estado
 * pueda mostrarlos sin que cada centro tenga que conocer al shell.
 */
public final class ActiveSurfaceZoomReporter {

    private static final List<DoubleConsumer> LISTENERS = new CopyOnWriteArrayList<>();

    private ActiveSurfaceZoomReporter() {
    }

    public static void report(double zoomFactor) {
        for (DoubleConsumer listener : LISTENERS) {
            listener.accept(zoomFactor);
        }
    }

    public static void subscribe(DoubleConsumer listener) {
        if (listener != null && !LISTENERS.contains(listener)) {
            LISTENERS.add(listener);
        }
    }
}
