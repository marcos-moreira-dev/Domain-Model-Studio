package com.marcosmoreira.domainmodelstudio.application.umlclass;

import com.marcosmoreira.domainmodelstudio.application.sourcecode.SourceCodeParseOutcome;
import com.marcosmoreira.domainmodelstudio.domain.umlclass.UmlClassDiagramDocument;

/** Documento UML generado junto con la trazabilidad completa del parsing que lo originó. */
public record SourceCodeUmlGenerationOutcome(
        UmlClassDiagramDocument document,
        SourceCodeParseOutcome parseOutcome
) {
    public SourceCodeUmlGenerationOutcome {
        if (document == null) {
            throw new IllegalArgumentException("El documento UML generado no puede ser nulo.");
        }
        if (parseOutcome == null) {
            throw new IllegalArgumentException("El resultado de parsing no puede ser nulo.");
        }
    }
}
