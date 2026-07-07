package com.marcosmoreira.domainmodelstudio.presentation.recent;

import java.nio.file.Path;
import java.util.Objects;

/** Entrada presentable de un proyecto .dms abierto o guardado recientemente. */
public record RecentProjectEntry(Path projectFile, long lastAccessEpochMillis) {
    public RecentProjectEntry {
        projectFile = Objects.requireNonNull(projectFile, "projectFile").toAbsolutePath().normalize();
        lastAccessEpochMillis = Math.max(0L, lastAccessEpochMillis);
    }

    public String displayName() {
        Path fileName = projectFile.getFileName();
        String name = fileName == null ? projectFile.toString() : fileName.toString();
        return name.toLowerCase(java.util.Locale.ROOT).endsWith(".dms")
                ? name.substring(0, Math.max(0, name.length() - 4))
                : name;
    }

    public String locationText() {
        Path parent = projectFile.getParent();
        return parent == null ? projectFile.toString() : parent.toString();
    }
}
