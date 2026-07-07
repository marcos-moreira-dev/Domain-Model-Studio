package com.marcosmoreira.domainmodelstudio.application.sourcecode;

/** Recibe progreso estructurado del pipeline de importación sin depender de JavaFX. */
@FunctionalInterface
public interface SourceCodeImportProgressObserver {

    SourceCodeImportProgressObserver NONE = progress -> { };

    void onProgress(SourceCodeImportProgress progress);
}
