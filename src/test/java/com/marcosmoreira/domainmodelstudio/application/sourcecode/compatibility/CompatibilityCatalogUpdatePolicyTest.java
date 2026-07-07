package com.marcosmoreira.domainmodelstudio.application.sourcecode.compatibility;

import org.junit.jupiter.api.Test;

import java.time.LocalDate;
import java.util.List;

import static org.junit.jupiter.api.Assertions.assertFalse;
import static org.junit.jupiter.api.Assertions.assertTrue;

class CompatibilityCatalogUpdatePolicyTest {
    private final CompatibilityCatalogUpdatePolicy policy = new CompatibilityCatalogUpdatePolicy();

    @Test
    void shouldRejectDifferentCatalogChannelAndVerifiedDateDowngrade() {
        CompatibilityCatalog current = catalog("main", "r2", LocalDate.of(2026, 7, 4));
        CompatibilityCatalog candidate = catalog("other", "r3", LocalDate.of(2026, 7, 3));

        CompatibilityCatalogUpdatePolicyAssessment assessment = policy.assess(current, candidate);

        assertFalse(assessment.allowed());
        assertTrue(assessment.reasons().stream().anyMatch(message -> message.contains("id")));
        assertTrue(assessment.reasons().stream().anyMatch(message -> message.contains("retrocede")));
    }

    @Test
    void shouldAllowNewerSnapshotInSameChannel() {
        assertTrue(policy.assess(
                catalog("main", "r1", LocalDate.of(2026, 7, 3)),
                catalog("main", "r2", LocalDate.of(2026, 7, 4))).allowed());
    }

    private static CompatibilityCatalog catalog(String id, String revision, LocalDate verifiedOn) {
        return new CompatibilityCatalog(
                new CompatibilityCatalogMetadata(id, revision, verifiedOn, ""),
                List.of(new CompatibilityRule(
                        "rule-" + revision,
                        SourceCompatibilityTechnologies.SPRING_BOOT,
                        CompatibilityVersionRange.majorLine(3),
                        SourceCompatibilityTechnologies.JAVA,
                        CompatibilityVersionRange.atLeast("17"),
                        "",
                        "https://example.test/" + revision)));
    }
}
