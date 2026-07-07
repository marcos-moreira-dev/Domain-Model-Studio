package com.marcosmoreira.domainmodelstudio.application.sourcecode.compatibility;

import com.marcosmoreira.domainmodelstudio.application.sourcecode.ParsedCodeConfidence;
import com.marcosmoreira.domainmodelstudio.application.sourcecode.SourceLanguage;
import org.junit.jupiter.api.Test;

import java.util.List;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertTrue;

class SourceCompatibilityProfileTest {

    @Test
    void autoWithOverridesPrefersManualOnlyWhereProvided() {
        VersionedTechnologySelection java = new VersionedTechnologySelection(
                SourceCompatibilityTechnologies.JAVA,
                "21",
                "17",
                ParsedCodeConfidence.HIGH,
                List.of()
        );
        VersionedTechnologySelection spring = VersionedTechnologySelection.detected(
                SourceCompatibilityTechnologies.SPRING_BOOT,
                "3.3.13",
                ParsedCodeConfidence.HIGH,
                List.of()
        );

        SourceCompatibilityProfile profile = new SourceCompatibilityProfile(
                "backend",
                "backend",
                "root-backend",
                CompatibilityProfileMode.AUTO_WITH_OVERRIDES,
                List.of(java, spring)
        );

        assertEquals("21", profile.effectiveVersion("java").orElseThrow());
        assertEquals("3.3.13", profile.effectiveVersion("spring-boot").orElseThrow());
        assertEquals(SourceLanguage.JAVA, profile.sourceLanguage());
        assertEquals("21", profile.effectiveLanguageVersion().orElseThrow().versionHint());
    }

    @Test
    void manualModeDoesNotSilentlyFallBackToDetectedVersion() {
        VersionedTechnologySelection angular = VersionedTechnologySelection.detected(
                SourceCompatibilityTechnologies.ANGULAR,
                "18.2.0",
                ParsedCodeConfidence.HIGH,
                List.of()
        );
        SourceCompatibilityProfile profile = new SourceCompatibilityProfile(
                "frontend",
                "frontend",
                "root-frontend",
                CompatibilityProfileMode.MANUAL,
                List.of(angular)
        );

        assertTrue(profile.effectiveVersion("angular").isEmpty());
    }
    @Test
    void rejectsFrameworkFromAnotherPrimaryLanguage() {
        boolean rejected = false;
        try {
            new SourceCompatibilityProfile(
                    "mixed",
                    "module",
                    "root",
                    CompatibilityProfileMode.MANUAL,
                    List.of(
                            VersionedTechnologySelection.manual(SourceCompatibilityTechnologies.JAVA, "21"),
                            VersionedTechnologySelection.manual(SourceCompatibilityTechnologies.ANGULAR, "18.2.0")
                    )
            );
        } catch (IllegalArgumentException expected) {
            rejected = true;
        }
        assertTrue(rejected);
    }

}
