package com.marcosmoreira.domainmodelstudio.application.sourcecode.incremental;

import com.marcosmoreira.domainmodelstudio.application.sourcecode.SourceLanguage;

/** Huella estable de un archivo fuente dentro de una sesión de repositorio. */
public record SourceWorkspaceFileFingerprint(
        String sourceRootId,
        String relativePath,
        SourceLanguage language,
        long sizeBytes,
        String contentSha256
) {
    public SourceWorkspaceFileFingerprint {
        sourceRootId = required(sourceRootId, "sourceRootId");
        relativePath = normalizePath(required(relativePath, "relativePath"));
        language = language == null ? SourceLanguage.UNKNOWN : language;
        sizeBytes = Math.max(0L, sizeBytes);
        contentSha256 = required(contentSha256, "contentSha256").toLowerCase();
    }

    public String key() {
        return sourceRootId + "|" + relativePath;
    }

    private static String required(String value, String label) {
        String normalized = value == null ? "" : value.strip();
        if (normalized.isBlank()) {
            throw new IllegalArgumentException(label + " no puede estar vacío.");
        }
        return normalized;
    }

    private static String normalizePath(String value) {
        return value.replace('\\', '/');
    }
}
