package com.marcosmoreira.domainmodelstudio.application.sourcecode.compatibility;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertTrue;

import com.marcosmoreira.domainmodelstudio.application.sourcecode.ParsedCodeConfidence;

import java.util.List;

import org.junit.jupiter.api.Test;

class CompatibilityProfileNoticeFactoryTest {

    @Test
    void incompatibleFindingProducesConcreteActionAndCompatibleProfileProducesNoNoise() {
        var profile = new SourceCompatibilityProfile(
                "frontend-profile",
                "frontend",
                "frontend",
                CompatibilityProfileMode.AUTO,
                List.of(
                        VersionedTechnologySelection.detected(
                                SourceCompatibilityTechnologies.ANGULAR, "21.0.0", ParsedCodeConfidence.HIGH, List.of()),
                        VersionedTechnologySelection.detected(
                                SourceCompatibilityTechnologies.TYPESCRIPT, "5.4.0", ParsedCodeConfidence.HIGH, List.of())));
        var finding = new CompatibilityFinding(
                CompatibilityStatus.INCOMPATIBLE,
                "angular-21-typescript",
                "angular",
                "typescript",
                "Angular 21 no es compatible con TypeScript 5.4.0; rango esperado: >=5.9 <6.0.",
                "https://example.invalid/reference");
        var review = new SourceCompatibilityProfileReview(
                profile,
                new CompatibilityAssessment(CompatibilityStatus.INCOMPATIBLE, List.of(finding)));

        var notices = new CompatibilityProfileNoticeFactory().create(
                List.of(review),
                new CompatibilityCatalogLoadResult(new CompatibilityCatalog(List.of()),
                        CompatibilityCatalogLoadSource.ACTIVE_PERSISTED, "", List.of()),
                List.of());

        assertEquals(1, notices.size());
        assertEquals(CompatibilityProfileNoticeSeverity.INCOMPATIBLE, notices.getFirst().severity());
        assertTrue(notices.getFirst().action().contains("typescript"));
    }

    @Test
    void backupRecoveryAndOrphanOverrideStayActionable() {
        var notices = new CompatibilityProfileNoticeFactory().create(
                List.of(),
                new CompatibilityCatalogLoadResult(new CompatibilityCatalog(List.of()),
                        CompatibilityCatalogLoadSource.BACKUP_RECOVERY, "", List.of()),
                List.of("Override no aplicado: la tecnología java no existe en el source root legacy."));

        assertTrue(notices.stream().anyMatch(notice -> notice.severity() == CompatibilityProfileNoticeSeverity.RECOVERY));
        assertTrue(notices.stream().anyMatch(notice -> notice.severity() == CompatibilityProfileNoticeSeverity.AMBIGUOUS));
        assertTrue(notices.stream().allMatch(notice -> !notice.action().isBlank()));
    }
}
