package com.marcosmoreira.domainmodelstudio.application.sourcecode.compatibility;

import java.nio.file.Path;
import java.util.List;
import java.util.Optional;

/** Resultado auditable de autodetectar versiones por módulo/source root. */
public record SourceCompatibilityDetectionResult(
        Path projectRoot,
        List<SourceCompatibilityProfile> profiles,
        List<String> warnings
) {
    public SourceCompatibilityDetectionResult {
        if (projectRoot == null) {
            throw new IllegalArgumentException("La raíz del proyecto detectado no puede ser nula.");
        }
        profiles = List.copyOf(profiles == null ? List.of() : profiles);
        warnings = List.copyOf(warnings == null ? List.of() : warnings);
    }

    public Optional<SourceCompatibilityProfile> profileForSourceRoot(String sourceRootId) {
        String normalized = sourceRootId == null ? "" : sourceRootId.strip();
        return profiles.stream()
                .filter(profile -> profile.sourceRootId().equals(normalized))
                .findFirst();
    }
}
