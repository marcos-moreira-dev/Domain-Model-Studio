package com.marcosmoreira.domainmodelstudio.application.sourcecode.capability;

import com.marcosmoreira.domainmodelstudio.application.sourcecode.SourceCodeParserPort;

/** Parser seleccionado junto con la evaluación de capacidad que justificó la selección. */
public record SourceCodeParserSelection(
        SourceCodeParserPort parser,
        SourceCodeParserCapability capability
) {
    public SourceCodeParserSelection {
        if (parser == null) {
            throw new IllegalArgumentException("El parser seleccionado no puede ser nulo.");
        }
        if (capability == null) {
            throw new IllegalArgumentException("La capacidad seleccionada no puede ser nula.");
        }
    }
}
