package com.marcosmoreira.domainmodelstudio.application.sourcecode.compatibility;

import org.junit.jupiter.api.Test;

import java.util.List;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertTrue;

class DefaultSourceCompatibilityCatalogTest {

    private final CompatibilityCatalog catalog = DefaultSourceCompatibilityCatalog.create();

    @Test
    void angular18Point2AcceptsTypeScript5Point5ButRejects5Point6() {
        CompatibilityAssessment compatible = catalog.evaluate(profile(
                VersionedTechnologySelection.manual(SourceCompatibilityTechnologies.TYPESCRIPT, "5.5.4"),
                VersionedTechnologySelection.manual(SourceCompatibilityTechnologies.ANGULAR, "18.2.0")
        ));
        CompatibilityAssessment incompatible = catalog.evaluate(profile(
                VersionedTechnologySelection.manual(SourceCompatibilityTechnologies.TYPESCRIPT, "5.6.0"),
                VersionedTechnologySelection.manual(SourceCompatibilityTechnologies.ANGULAR, "18.2.0")
        ));

        assertEquals(CompatibilityStatus.COMPATIBLE, compatible.status());
        assertEquals(CompatibilityStatus.INCOMPATIBLE, incompatible.status());
    }

    @Test
    void springBootKnownPatchUsesConservativeOfficialRule() {
        CompatibilityAssessment compatible = catalog.evaluate(profile(
                VersionedTechnologySelection.manual(SourceCompatibilityTechnologies.JAVA, "21"),
                VersionedTechnologySelection.manual(SourceCompatibilityTechnologies.SPRING_BOOT, "3.3.13")
        ));
        CompatibilityAssessment incompatible = catalog.evaluate(profile(
                VersionedTechnologySelection.manual(SourceCompatibilityTechnologies.JAVA, "24"),
                VersionedTechnologySelection.manual(SourceCompatibilityTechnologies.SPRING_BOOT, "3.3.13")
        ));

        assertEquals(CompatibilityStatus.COMPATIBLE, compatible.status());
        assertEquals(CompatibilityStatus.INCOMPATIBLE, incompatible.status());
    }

    @Test
    void uncoveredSpringPatchIsUnknownInsteadOfExtrapolated() {
        CompatibilityAssessment assessment = catalog.evaluate(profile(
                VersionedTechnologySelection.manual(SourceCompatibilityTechnologies.JAVA, "21"),
                VersionedTechnologySelection.manual(SourceCompatibilityTechnologies.SPRING_BOOT, "3.3.2")
        ));

        assertEquals(CompatibilityStatus.UNKNOWN, assessment.status());
        assertTrue(assessment.findings().stream().anyMatch(finding -> finding.message().contains("no contiene una regla")));
    }

    @Test
    void catalogExposesItsVerificationRevision() {
        assertEquals("2026.07.03", catalog.metadata().revision());
        assertTrue(catalog.metadata().verifiedOn() != null);
    }

    private static SourceCompatibilityProfile profile(VersionedTechnologySelection... selections) {
        return new SourceCompatibilityProfile(
                "profile",
                "module",
                "root",
                CompatibilityProfileMode.MANUAL,
                List.of(selections)
        );
    }
}
