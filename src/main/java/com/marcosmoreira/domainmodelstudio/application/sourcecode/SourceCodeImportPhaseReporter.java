package com.marcosmoreira.domainmodelstudio.application.sourcecode;

import java.util.Objects;
import java.util.concurrent.CancellationException;

/**
 * Publica mensajes de progreso enriquecidos con fase, tiempo transcurrido y memoria usada por la JVM.
 * También expone progreso estructurado y respeta cancelación cooperativa por interrupción.
 */
public final class SourceCodeImportPhaseReporter {
    private final SourceCodeImportProgressListener delegate;
    private final SourceCodeImportProgressObserver observer;
    private final SourceCodeImportAuditTrail auditTrail;
    private SourceCodeImportStage currentStage = SourceCodeImportStage.DISCOVERING_SOURCES;

    private SourceCodeImportPhaseReporter(
            SourceCodeImportProgressListener delegate,
            SourceCodeImportProgressObserver observer,
            SourceCodeImportAuditTrail auditTrail
    ) {
        this.delegate = delegate == null ? SourceCodeImportProgressListener.NONE : delegate;
        this.observer = observer == null ? SourceCodeImportProgressObserver.NONE : observer;
        this.auditTrail = Objects.requireNonNull(auditTrail, "auditTrail");
    }

    public static SourceCodeImportPhaseReporter start(SourceCodeImportProgressListener delegate) {
        return start(delegate, SourceCodeImportProgressObserver.NONE);
    }

    public static SourceCodeImportPhaseReporter start(
            SourceCodeImportProgressListener delegate,
            SourceCodeImportProgressObserver observer
    ) {
        return new SourceCodeImportPhaseReporter(delegate, observer, new SourceCodeImportAuditTrail());
    }

    public void stage(SourceCodeImportStage stage, String message) {
        checkCancelled();
        currentStage = Objects.requireNonNull(stage, "stage");
        SourceCodeImportAuditEvent event = auditTrail.record(stage.displayName(), message);
        delegate.onProgress(event.displayLine());
        observer.onProgress(SourceCodeImportProgress.at(stage, message));
    }

    /** Compatibilidad para fases históricas no estructuradas. */
    public void stage(String phase, String message) {
        checkCancelled();
        SourceCodeImportAuditEvent event = auditTrail.record(phase, message);
        delegate.onProgress(event.displayLine());
        observer.onProgress(SourceCodeImportProgress.at(currentStage, message));
    }

    public void progress(String message) {
        checkCancelled();
        SourceCodeImportAuditEvent event = auditTrail.record("Progreso", message);
        delegate.onProgress(event.displayLine());
        observer.onProgress(SourceCodeImportProgress.at(currentStage, message));
    }

    public SourceCodeImportAuditTrail auditTrail() {
        return auditTrail;
    }

    private void checkCancelled() {
        if (Thread.currentThread().isInterrupted()) {
            throw new CancellationException("Importación desde código cancelada.");
        }
    }
}
