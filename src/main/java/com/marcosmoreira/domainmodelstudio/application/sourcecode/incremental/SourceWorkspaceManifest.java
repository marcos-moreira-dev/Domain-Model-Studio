package com.marcosmoreira.domainmodelstudio.application.sourcecode.incremental;

import java.util.Comparator;
import java.util.LinkedHashMap;
import java.util.List;
import java.util.Map;

/** Manifiesto efímero por archivo para detectar cambios finos entre refrescos. */
public record SourceWorkspaceManifest(
        String schemaVersion,
        List<SourceWorkspaceFileFingerprint> files
) {
    public SourceWorkspaceManifest {
        schemaVersion = required(schemaVersion);
        files = List.copyOf(files == null ? List.of() : files.stream()
                .sorted(Comparator.comparing(SourceWorkspaceFileFingerprint::key))
                .toList());
    }

    public static SourceWorkspaceManifest unavailable() {
        return new SourceWorkspaceManifest("unavailable", List.of());
    }

    public boolean available() {
        return !"unavailable".equals(schemaVersion);
    }

    public Map<String, SourceWorkspaceFileFingerprint> filesByKey() {
        Map<String, SourceWorkspaceFileFingerprint> indexed = new LinkedHashMap<>();
        files.forEach(file -> indexed.put(file.key(), file));
        return Map.copyOf(indexed);
    }

    private static String required(String value) {
        String normalized = value == null ? "" : value.strip();
        if (normalized.isBlank()) {
            throw new IllegalArgumentException("schemaVersion no puede estar vacío.");
        }
        return normalized;
    }
}
