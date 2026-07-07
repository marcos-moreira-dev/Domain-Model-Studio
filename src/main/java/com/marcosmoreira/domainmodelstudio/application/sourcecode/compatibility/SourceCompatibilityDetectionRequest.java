package com.marcosmoreira.domainmodelstudio.application.sourcecode.compatibility;

import com.marcosmoreira.domainmodelstudio.application.sourcecode.SourceRoot;

import java.nio.file.Path;
import java.util.List;

/** Solicitud neutral para detectar perfiles versionados a partir de descriptores reales del proyecto. */
public record SourceCompatibilityDetectionRequest(
        Path projectRoot,
        List<SourceRoot> sourceRoots,
        CompatibilityProfileMode mode
) {
    public SourceCompatibilityDetectionRequest {
        if (projectRoot == null) {
            throw new IllegalArgumentException("La raíz del proyecto para detectar compatibilidad no puede ser nula.");
        }
        sourceRoots = List.copyOf(sourceRoots == null ? List.of() : sourceRoots);
        mode = mode == null ? CompatibilityProfileMode.AUTO : mode;
    }
}
