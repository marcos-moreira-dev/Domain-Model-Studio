package com.marcosmoreira.domainmodelstudio.application.sourcecode.compatibility;

import org.junit.jupiter.api.Test;

import java.time.LocalDate;
import java.util.List;

import static org.junit.jupiter.api.Assertions.assertFalse;
import static org.junit.jupiter.api.Assertions.assertTrue;

class CompatibilityCatalogValidatorTest {
    private final CompatibilityCatalogValidator validator = new CompatibilityCatalogValidator();

    @Test
    void shouldRejectDuplicateRuleIdsAndSelfRelations() {
        CompatibilityTechnology java = SourceCompatibilityTechnologies.JAVA;
        CompatibilityRule first = new CompatibilityRule(
                "dup", java, CompatibilityVersionRange.majorLine(21), java,
                CompatibilityVersionRange.majorLine(21), "", "");
        CompatibilityRule second = new CompatibilityRule(
                "dup", SourceCompatibilityTechnologies.SPRING_BOOT, CompatibilityVersionRange.majorLine(3), java,
                CompatibilityVersionRange.atLeast("17"), "", "https://example.test");
        CompatibilityCatalog catalog = new CompatibilityCatalog(
                new CompatibilityCatalogMetadata("catalog", "r1", LocalDate.of(2026, 7, 4), ""),
                List.of(first, second));

        CompatibilityCatalogValidation validation = validator.validate(catalog);

        assertFalse(validation.valid());
        assertTrue(validation.errors().stream().anyMatch(message -> message.contains("duplicado")));
        assertTrue(validation.errors().stream().anyMatch(message -> message.contains("consigo misma")));
    }

    @Test
    void shouldAcceptExplicitVersionedCatalog() {
        assertTrue(validator.validate(DefaultSourceCompatibilityCatalog.create()).valid());
    }
}
