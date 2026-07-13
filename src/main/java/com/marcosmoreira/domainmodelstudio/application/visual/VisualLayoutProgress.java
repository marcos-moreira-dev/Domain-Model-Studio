package com.marcosmoreira.domainmodelstudio.application.visual;

import java.util.Objects;
import java.util.concurrent.Callable;
import java.util.function.Consumer;

/** Contexto acotado al hilo para observar un cálculo visual sin acoplar el dominio a JavaFX. */
public final class VisualLayoutProgress {

    private static final ThreadLocal<Consumer<Update>> REPORTER = new ThreadLocal<>();

    private VisualLayoutProgress() { }

    public static <T> T track(Consumer<Update> reporter, Callable<T> calculation) throws Exception {
        Objects.requireNonNull(reporter, "reporter");
        Objects.requireNonNull(calculation, "calculation");
        Consumer<Update> previous = REPORTER.get();
        REPORTER.set(reporter);
        try {
            return calculation.call();
        } finally {
            if (previous == null) {
                REPORTER.remove();
            } else {
                REPORTER.set(previous);
            }
        }
    }

    static void report(String message, double progress) {
        Consumer<Update> reporter = REPORTER.get();
        if (reporter != null) {
            reporter.accept(new Update(message, progress));
        }
    }

    public record Update(String message, double progress) {
        public Update {
            message = message == null || message.isBlank() ? "Preparando diagrama…" : message.strip();
            progress = Double.isFinite(progress) ? Math.max(0.0, Math.min(1.0, progress)) : -1.0;
        }
    }
}
