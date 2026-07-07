package com.marcosmoreira.domainmodelstudio.application.sourcecode.incremental;

import java.util.List;

/** Diferencias físicas por archivo entre dos snapshots de workspace. */
public record SourceWorkspaceChangeSet(
        List<String> addedFiles,
        List<String> modifiedFiles,
        List<String> deletedFiles,
        List<String> unchangedFiles
) {
    public SourceWorkspaceChangeSet {
        addedFiles = immutable(addedFiles);
        modifiedFiles = immutable(modifiedFiles);
        deletedFiles = immutable(deletedFiles);
        unchangedFiles = immutable(unchangedFiles);
    }

    public static SourceWorkspaceChangeSet unavailable() {
        return new SourceWorkspaceChangeSet(List.of(), List.of(), List.of(), List.of());
    }

    public boolean hasChanges() {
        return !addedFiles.isEmpty() || !modifiedFiles.isEmpty() || !deletedFiles.isEmpty();
    }

    public int changedFileCount() {
        return addedFiles.size() + modifiedFiles.size() + deletedFiles.size();
    }

    public String summary() {
        return addedFiles.size() + " nuevos, " + modifiedFiles.size() + " modificados, "
                + deletedFiles.size() + " eliminados, " + unchangedFiles.size() + " reutilizables";
    }

    private static List<String> immutable(List<String> values) {
        return List.copyOf(values == null ? List.of() : values.stream().sorted().toList());
    }
}
