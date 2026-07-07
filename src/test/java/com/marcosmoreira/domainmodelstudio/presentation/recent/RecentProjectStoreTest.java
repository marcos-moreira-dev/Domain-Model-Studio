package com.marcosmoreira.domainmodelstudio.presentation.recent;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertTrue;

import java.nio.file.Files;
import java.nio.file.Path;
import java.time.Clock;
import java.time.Instant;
import java.time.ZoneOffset;
import java.util.UUID;
import java.util.prefs.Preferences;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.io.TempDir;

class RecentProjectStoreTest {

    @TempDir
    Path tempDir;

    @Test
    void recordsDeduplicatesAndPrunesMissingProjects() throws Exception {
        Preferences preferences = Preferences.userRoot().node(
                "/com/marcosmoreira/domainmodelstudio/tests/recent-" + UUID.randomUUID());
        try {
            Clock clock = Clock.fixed(Instant.parse("2026-07-06T20:00:00Z"), ZoneOffset.UTC);
            RecentProjectStore store = new RecentProjectStore(preferences, clock);
            Path first = Files.createFile(tempDir.resolve("alpha.dms"));
            Path second = Files.createFile(tempDir.resolve("beta.dms"));

            store.record(first);
            store.record(second);
            store.record(first);

            var loaded = store.load();
            assertEquals(2, loaded.size());
            assertEquals(first.toAbsolutePath().normalize(), loaded.getFirst().projectFile());
            assertEquals("alpha", loaded.getFirst().displayName());

            Files.delete(first);
            var pruned = store.load();
            assertEquals(1, pruned.size());
            assertEquals(second.toAbsolutePath().normalize(), pruned.getFirst().projectFile());
            assertTrue(pruned.getFirst().locationText().contains(tempDir.getFileName().toString()));
        } finally {
            preferences.removeNode();
        }
    }
}
