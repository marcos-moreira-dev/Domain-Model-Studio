package com.marcosmoreira.domainmodelstudio.application.sourcecode.incremental;

import java.util.ArrayList;
import java.util.List;
import java.util.Map;

/** Compara manifiestos por identidad de archivo y SHA-256 de contenido. */
public final class SourceWorkspaceManifestDiffer {
    public SourceWorkspaceChangeSet compare(SourceWorkspaceManifest previous, SourceWorkspaceManifest current) {
        if (previous == null || current == null || !previous.available() || !current.available()) {
            return SourceWorkspaceChangeSet.unavailable();
        }
        Map<String, SourceWorkspaceFileFingerprint> before = previous.filesByKey();
        Map<String, SourceWorkspaceFileFingerprint> after = current.filesByKey();
        List<String> added = new ArrayList<>();
        List<String> modified = new ArrayList<>();
        List<String> deleted = new ArrayList<>();
        List<String> unchanged = new ArrayList<>();

        after.forEach((key, file) -> {
            SourceWorkspaceFileFingerprint old = before.get(key);
            if (old == null) {
                added.add(file.relativePath());
            } else if (old.contentSha256().equals(file.contentSha256())) {
                unchanged.add(file.relativePath());
            } else {
                modified.add(file.relativePath());
            }
        });
        before.forEach((key, file) -> {
            if (!after.containsKey(key)) {
                deleted.add(file.relativePath());
            }
        });
        return new SourceWorkspaceChangeSet(added, modified, deleted, unchanged);
    }
}
