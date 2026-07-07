package com.marcosmoreira.domainmodelstudio.application.sourcecode.incremental;

import com.marcosmoreira.domainmodelstudio.application.sourcecode.ParsedCodeProject;

/** Resultado de una partición de parsing, indicando si provino del caché. */
public record SourceCodeCachedParse(ParsedCodeProject project, boolean cacheHit) {
    public SourceCodeCachedParse {
        if (project == null) {
            throw new IllegalArgumentException("El proyecto parcial cacheado no puede ser nulo.");
        }
    }

    public static SourceCodeCachedParse hit(ParsedCodeProject project) {
        return new SourceCodeCachedParse(project, true);
    }

    public static SourceCodeCachedParse computed(ParsedCodeProject project) {
        return new SourceCodeCachedParse(project, false);
    }
}
