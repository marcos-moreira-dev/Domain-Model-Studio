package com.marcosmoreira.domainmodelstudio.presentation.recent;

import java.nio.file.Files;
import java.nio.file.Path;
import java.time.Clock;
import java.util.ArrayList;
import java.util.List;
import java.util.Locale;
import java.util.Objects;
import java.util.prefs.BackingStoreException;
import java.util.prefs.Preferences;

/** Persistencia local pequeña y acotada para la sección Recientes de la pantalla de inicio. */
public final class RecentProjectStore {
    private static final String NODE = "/com/marcosmoreira/domainmodelstudio/recent-projects";
    private static final int MAX_ENTRIES = 8;

    private final Preferences preferences;
    private final Clock clock;

    public RecentProjectStore() {
        this(Preferences.userRoot().node(NODE), Clock.systemUTC());
    }

    public RecentProjectStore(Preferences preferences, Clock clock) {
        this.preferences = Objects.requireNonNull(preferences, "preferences");
        this.clock = clock == null ? Clock.systemUTC() : clock;
    }

    public synchronized List<RecentProjectEntry> load() {
        List<RecentProjectEntry> entries = new ArrayList<>();
        for (int index = 0; index < MAX_ENTRIES; index++) {
            String rawPath = preferences.get(pathKey(index), "").strip();
            if (rawPath.isBlank()) {
                continue;
            }
            try {
                Path path = Path.of(rawPath).toAbsolutePath().normalize();
                if (isUsableProjectFile(path)) {
                    entries.add(new RecentProjectEntry(path, preferences.getLong(timeKey(index), 0L)));
                }
            } catch (RuntimeException ignored) {
                // Una preferencia corrupta no debe impedir abrir la aplicación.
            }
        }
        entries.sort(java.util.Comparator.comparingLong(RecentProjectEntry::lastAccessEpochMillis).reversed());
        persist(entries);
        return List.copyOf(entries);
    }

    public synchronized List<RecentProjectEntry> record(Path projectFile) {
        Path normalized = normalizeProjectFile(projectFile);
        List<RecentProjectEntry> entries = new ArrayList<>(load());
        entries.removeIf(entry -> entry.projectFile().equals(normalized));
        entries.addFirst(new RecentProjectEntry(normalized, clock.millis()));
        if (entries.size() > MAX_ENTRIES) {
            entries = new ArrayList<>(entries.subList(0, MAX_ENTRIES));
        }
        persist(entries);
        return List.copyOf(entries);
    }

    public synchronized List<RecentProjectEntry> remove(Path projectFile) {
        Path normalized = projectFile == null ? null : projectFile.toAbsolutePath().normalize();
        List<RecentProjectEntry> entries = new ArrayList<>(load());
        if (normalized != null) {
            entries.removeIf(entry -> entry.projectFile().equals(normalized));
        }
        persist(entries);
        return List.copyOf(entries);
    }

    private void persist(List<RecentProjectEntry> entries) {
        try {
            preferences.clear();
        } catch (BackingStoreException ignored) {
            // Se reescriben las claves conocidas aunque clear falle.
        }
        int count = Math.min(MAX_ENTRIES, entries == null ? 0 : entries.size());
        for (int index = 0; index < count; index++) {
            RecentProjectEntry entry = entries.get(index);
            preferences.put(pathKey(index), entry.projectFile().toString());
            preferences.putLong(timeKey(index), entry.lastAccessEpochMillis());
        }
        try {
            preferences.flush();
        } catch (BackingStoreException ignored) {
            // Preferencias recientes son una comodidad, no datos del proyecto.
        }
    }

    private static Path normalizeProjectFile(Path projectFile) {
        Path normalized = Objects.requireNonNull(projectFile, "projectFile").toAbsolutePath().normalize();
        if (!isDmsFile(normalized)) {
            throw new IllegalArgumentException("El proyecto reciente debe ser un archivo .dms.");
        }
        return normalized;
    }

    private static boolean isUsableProjectFile(Path path) {
        return isDmsFile(path) && Files.isRegularFile(path);
    }

    private static boolean isDmsFile(Path path) {
        Path fileName = path == null ? null : path.getFileName();
        return fileName != null && fileName.toString().toLowerCase(Locale.ROOT).endsWith(".dms");
    }

    private static String pathKey(int index) {
        return "item." + index + ".path";
    }

    private static String timeKey(int index) {
        return "item." + index + ".time";
    }
}
