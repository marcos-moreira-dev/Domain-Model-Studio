package com.marcosmoreira.domainmodelstudio.application.sourcecode.session;

import java.nio.file.Path;

/** Identidad normalizada del repositorio asociado a una sesión efímera. */
public record SourceRepositoryIdentity(Path rootPath, String key) {
    public SourceRepositoryIdentity {
        if (rootPath == null) {
            throw new IllegalArgumentException("La raíz del repositorio no puede ser nula.");
        }
        rootPath = rootPath.toAbsolutePath().normalize();
        key = key == null || key.isBlank() ? rootPath.toString() : key.strip();
    }

    public static SourceRepositoryIdentity from(Path rootPath) {
        Path normalized = rootPath.toAbsolutePath().normalize();
        return new SourceRepositoryIdentity(normalized, normalized.toString());
    }
}
