package com.marcosmoreira.domainmodelstudio.application.sourcecode.compatibility;

import org.junit.jupiter.api.Test;

import static org.junit.jupiter.api.Assertions.assertFalse;
import static org.junit.jupiter.api.Assertions.assertTrue;

class CompatibilityVersionRangeTest {

    @Test
    void comparesNumericVersionsWithoutLexicographicErrors() {
        CompatibilityVersionRange range = CompatibilityVersionRange.closedOpen("5.8", "6.0");

        assertTrue(range.matches("5.8.0"));
        assertTrue(range.matches("5.10.2"));
        assertFalse(range.matches("6.0.0"));
        assertFalse(range.matches("5.7.9"));
    }

    @Test
    void rejectsUninterpretedRangeExpressionsInsteadOfGuessing() {
        assertFalse(CompatibilityVersionRange.majorLine(21).matches("^21.0.0"));
        assertFalse(CompatibilityVersionRange.majorLine(21).matches(">=21 <22"));
        assertFalse(CompatibilityVersionRange.majorLine(21).matches("21-ea"));
    }
}
