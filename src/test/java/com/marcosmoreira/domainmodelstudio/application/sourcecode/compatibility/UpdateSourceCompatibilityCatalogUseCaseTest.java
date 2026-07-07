package com.marcosmoreira.domainmodelstudio.application.sourcecode.compatibility;

import org.junit.jupiter.api.Test;

import java.time.LocalDate;
import java.util.List;

import static org.junit.jupiter.api.Assertions.assertEquals;

class UpdateSourceCompatibilityCatalogUseCaseTest {

    @Test
    void shouldRejectDowngradeBeforeRepositoryReplacement() {
        CompatibilityCatalog current = catalog("r2", LocalDate.of(2026, 7, 4));
        RecordingRepository repository = new RecordingRepository(current);
        UpdateSourceCompatibilityCatalogUseCase useCase = new UpdateSourceCompatibilityCatalogUseCase(
                repository, new CompatibilityCatalogValidator());

        CompatibilityCatalogUpdateResult result = useCase.update(
                catalog("r1", LocalDate.of(2026, 7, 3)), "");

        assertEquals(CompatibilityCatalogUpdateStatus.REJECTED, result.status());
        assertEquals(0, repository.replaceCalls);
    }

    private static CompatibilityCatalog catalog(String revision, LocalDate date) {
        return new CompatibilityCatalog(
                new CompatibilityCatalogMetadata("channel", revision, date, ""),
                List.of(new CompatibilityRule(
                        "rule-" + revision,
                        SourceCompatibilityTechnologies.SPRING_BOOT,
                        CompatibilityVersionRange.majorLine(3),
                        SourceCompatibilityTechnologies.JAVA,
                        CompatibilityVersionRange.atLeast("17"),
                        "",
                        "https://example.test/" + revision)));
    }

    private static final class RecordingRepository implements CompatibilityCatalogRepositoryPort {
        private final CompatibilityCatalog current;
        private int replaceCalls;

        private RecordingRepository(CompatibilityCatalog current) {
            this.current = current;
        }

        @Override
        public CompatibilityCatalogLoadResult load() {
            return new CompatibilityCatalogLoadResult(
                    current, CompatibilityCatalogLoadSource.ACTIVE_PERSISTED, "", List.of());
        }

        @Override
        public CompatibilityCatalogUpdateResult replace(CompatibilityCatalog candidate, String expectedSha256) {
            replaceCalls++;
            return new CompatibilityCatalogUpdateResult(
                    CompatibilityCatalogUpdateStatus.UPDATED, candidate.metadata(), "", List.of());
        }
    }
}
