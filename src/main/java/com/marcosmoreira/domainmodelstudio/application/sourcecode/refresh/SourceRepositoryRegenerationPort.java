package com.marcosmoreira.domainmodelstudio.application.sourcecode.refresh;

import com.marcosmoreira.domainmodelstudio.application.sourcecode.SourceCodeImportRequest;
import com.marcosmoreira.domainmodelstudio.application.umlclass.SourceCodeUmlGenerationOutcome;

/** Puerto mínimo para volver a analizar explícitamente un repositorio fuente. */
@FunctionalInterface
public interface SourceRepositoryRegenerationPort {
    SourceCodeUmlGenerationOutcome regenerate(SourceCodeImportRequest request);
}
