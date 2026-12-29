package com.marcosmoreira.domainmodelstudio.application.theory;

import java.io.IOException;
import java.nio.file.Path;

/** Publica la guía académica como PDF de lectura en el destino indicado. */
public interface ExportTheoryGuidePdfUseCase {

    Path export(TheoryGuidePdfContent content, Path destinationFile) throws IOException;
}
