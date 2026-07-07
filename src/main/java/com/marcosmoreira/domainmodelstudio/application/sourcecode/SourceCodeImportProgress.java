package com.marcosmoreira.domainmodelstudio.application.sourcecode;

import java.util.Objects;

/** Snapshot inmutable de progreso para UI, logs y pruebas de ciclo de vida. */
public record SourceCodeImportProgress(SourceCodeImportStage stage, double progress, String message) {

    public SourceCodeImportProgress {
        stage = Objects.requireNonNull(stage, "stage");
        progress = Math.max(0.0, Math.min(1.0, progress));
        message = message == null || message.isBlank() ? stage.displayName() : message.strip();
    }

    public static SourceCodeImportProgress at(SourceCodeImportStage stage, String message) {
        return new SourceCodeImportProgress(stage, stage.progress(), message);
    }

    public String displayLine() {
        return stage.displayName() + " · " + message;
    }
}
