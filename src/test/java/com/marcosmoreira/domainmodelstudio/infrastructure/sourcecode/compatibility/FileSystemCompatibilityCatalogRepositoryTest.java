package com.marcosmoreira.domainmodelstudio.infrastructure.sourcecode.compatibility;

import com.marcosmoreira.domainmodelstudio.application.sourcecode.compatibility.CompatibilityCatalog;
import com.marcosmoreira.domainmodelstudio.application.sourcecode.compatibility.CompatibilityCatalogLoadSource;
import com.marcosmoreira.domainmodelstudio.application.sourcecode.compatibility.CompatibilityCatalogMetadata;
import com.marcosmoreira.domainmodelstudio.application.sourcecode.compatibility.CompatibilityCatalogUpdateStatus;
import com.marcosmoreira.domainmodelstudio.application.sourcecode.compatibility.CompatibilityRule;
import com.marcosmoreira.domainmodelstudio.application.sourcecode.compatibility.CompatibilityVersionRange;
import com.marcosmoreira.domainmodelstudio.application.sourcecode.compatibility.DefaultSourceCompatibilityCatalog;
import com.marcosmoreira.domainmodelstudio.application.sourcecode.compatibility.SourceCompatibilityTechnologies;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.io.TempDir;

import java.nio.file.Files;
import java.nio.file.Path;
import java.time.LocalDate;
import java.util.List;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertFalse;
import static org.junit.jupiter.api.Assertions.assertTrue;

class FileSystemCompatibilityCatalogRepositoryTest {

    @Test
    void shouldFallbackThenPersistAtomicallyAndRecoverPreviousBackup(@TempDir Path tempDir) throws Exception {
        CompatibilityCatalog fallback = DefaultSourceCompatibilityCatalog.create();
        FileSystemCompatibilityCatalogRepository repository =
                new FileSystemCompatibilityCatalogRepository(tempDir, () -> fallback);

        assertEquals(CompatibilityCatalogLoadSource.EMBEDDED_FALLBACK, repository.load().source());

        CompatibilityCatalog r2 = catalog("r2", LocalDate.of(2026, 7, 4), ">=17");
        assertEquals(CompatibilityCatalogUpdateStatus.UPDATED, repository.replace(r2, "").status());
        assertEquals("r2", repository.load().catalog().metadata().revision());

        CompatibilityCatalog r3 = catalog("r3", LocalDate.of(2026, 7, 5), ">=21");
        assertEquals(CompatibilityCatalogUpdateStatus.UPDATED, repository.replace(r3, "").status());
        assertTrue(Files.isRegularFile(tempDir.resolve(FileSystemCompatibilityCatalogRepository.BACKUP_FILE)));

        Files.writeString(tempDir.resolve(FileSystemCompatibilityCatalogRepository.ACTIVE_FILE), "{corrupt");
        var recovered = repository.load();
        assertEquals(CompatibilityCatalogLoadSource.BACKUP_RECOVERY, recovered.source());
        assertEquals("r2", recovered.catalog().metadata().revision());
    }

    @Test
    void shouldRejectChecksumMismatchWithoutChangingActiveSnapshot(@TempDir Path tempDir) {
        FileSystemCompatibilityCatalogRepository repository =
                new FileSystemCompatibilityCatalogRepository(tempDir, DefaultSourceCompatibilityCatalog::create);
        CompatibilityCatalog candidate = catalog("r2", LocalDate.of(2026, 7, 4), ">=17");

        var update = repository.replace(candidate, "0".repeat(64));

        assertEquals(CompatibilityCatalogUpdateStatus.REJECTED, update.status());
        assertEquals(CompatibilityCatalogLoadSource.EMBEDDED_FALLBACK, repository.load().source());
        assertFalse(Files.exists(tempDir.resolve(FileSystemCompatibilityCatalogRepository.ACTIVE_FILE)));
    }

    @Test
    void shouldRejectSameRevisionWithDifferentContent(@TempDir Path tempDir) {
        FileSystemCompatibilityCatalogRepository repository =
                new FileSystemCompatibilityCatalogRepository(tempDir, DefaultSourceCompatibilityCatalog::create);
        assertEquals(CompatibilityCatalogUpdateStatus.UPDATED,
                repository.replace(catalog("r2", LocalDate.of(2026, 7, 4), ">=17"), "").status());

        var collision = repository.replace(catalog("r2", LocalDate.of(2026, 7, 4), ">=21"), "");

        assertEquals(CompatibilityCatalogUpdateStatus.REJECTED, collision.status());
        assertEquals(">=17", repository.load().catalog().rules().getFirst().supportedVersions().displayExpression());
    }

    private static CompatibilityCatalog catalog(String revision, LocalDate date, String rangeLabel) {
        CompatibilityVersionRange javaRange = rangeLabel.equals(">=21")
                ? CompatibilityVersionRange.atLeast("21")
                : CompatibilityVersionRange.atLeast("17");
        return new CompatibilityCatalog(
                new CompatibilityCatalogMetadata("dms-default-source-compatibility", revision, date, "test"),
                List.of(new CompatibilityRule(
                        "spring-java-" + revision,
                        SourceCompatibilityTechnologies.SPRING_BOOT,
                        CompatibilityVersionRange.majorLine(3),
                        SourceCompatibilityTechnologies.JAVA,
                        javaRange,
                        "test",
                        "https://example.test/" + revision)));
    }
}
