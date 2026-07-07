package com.marcosmoreira.domainmodelstudio.application.sourcecode.incremental;

import com.marcosmoreira.domainmodelstudio.application.sourcecode.ParsedCodeProject;

/** Resultado incremental con conteo de archivos reutilizados y recalculados. */
public record SourceCodeSelectiveCachedParse(
        ParsedCodeProject project,
        int reusedFiles,
        int reparsedFiles,
        SourceCodeIncrementalParsingScope scope
) {
    public SourceCodeSelectiveCachedParse {
        if (project == null) {
            throw new IllegalArgumentException("El proyecto incremental no puede ser nulo.");
        }
        reusedFiles = Math.max(0, reusedFiles);
        reparsedFiles = Math.max(0, reparsedFiles);
        scope = scope == null ? SourceCodeIncrementalParsingScope.PARTITION : scope;
    }

    public static SourceCodeSelectiveCachedParse partition(SourceCodeCachedParse cached, int fileCount) {
        int count = Math.max(0, fileCount);
        return new SourceCodeSelectiveCachedParse(
                cached.project(), cached.cacheHit() ? count : 0, cached.cacheHit() ? 0 : count,
                SourceCodeIncrementalParsingScope.PARTITION);
    }
}
