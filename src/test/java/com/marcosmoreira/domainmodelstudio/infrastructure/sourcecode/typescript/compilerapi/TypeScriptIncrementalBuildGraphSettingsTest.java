package com.marcosmoreira.domainmodelstudio.infrastructure.sourcecode.typescript.compilerapi;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertTrue;

import org.junit.jupiter.api.Test;

class TypeScriptIncrementalBuildGraphSettingsTest {
    @Test
    void defaultsShouldBeConservativeAndBounded() {
        var settings = TypeScriptIncrementalBuildGraphSettings.defaults();
        assertTrue(settings.enabled());
        assertTrue(settings.requireCompilerVersionMatch());
        assertEquals(16L * 1024 * 1024, settings.maxBuildInfoBytes());
    }

    @Test
    void invalidConstructorLimitShouldBeRejected() {
        boolean rejected = false;
        try {
            new TypeScriptIncrementalBuildGraphSettings(true, 10, true);
        } catch (IllegalArgumentException expected) {
            rejected = true;
        }
        assertTrue(rejected);
    }
}
