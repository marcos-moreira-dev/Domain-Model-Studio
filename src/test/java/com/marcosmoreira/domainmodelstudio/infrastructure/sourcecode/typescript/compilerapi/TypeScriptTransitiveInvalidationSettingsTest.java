package com.marcosmoreira.domainmodelstudio.infrastructure.sourcecode.typescript.compilerapi;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertThrows;
import static org.junit.jupiter.api.Assertions.assertTrue;

import org.junit.jupiter.api.Test;

class TypeScriptTransitiveInvalidationSettingsTest {
    @Test
    void defaultsShouldBeConservativeAndBounded() {
        var settings = TypeScriptTransitiveInvalidationSettings.defaults();
        assertTrue(settings.enabled());
        assertEquals(50_000, settings.maxAffectedFiles());
        assertEquals(100, settings.maxAffectedPathMetadata());
    }

    @Test
    void invalidBoundsShouldBeRejected() {
        assertThrows(IllegalArgumentException.class,
                () -> new TypeScriptTransitiveInvalidationSettings(true, 0, 100));
        assertThrows(IllegalArgumentException.class,
                () -> new TypeScriptTransitiveInvalidationSettings(true, 50_000, 2_001));
    }
}
