package com.marcosmoreira.domainmodelstudio.presentation.umlclass;

import static org.junit.jupiter.api.Assertions.assertEquals;

import java.util.UUID;
import java.util.prefs.Preferences;
import org.junit.jupiter.api.AfterEach;
import org.junit.jupiter.api.Test;

class UmlClassSourceSizeIndicatorSettingsTest {

    private final Preferences preferences = Preferences.userRoot().node(
            "/com/marcosmoreira/domainmodelstudio/tests/source-size/" + UUID.randomUUID());

    @AfterEach
    void cleanup() throws Exception {
        preferences.removeNode();
    }

    @Test
    void shouldUseProductDefaultsAndPersistConfiguredThresholds() {
        UmlClassSourceSizeIndicatorSettings settings = new UmlClassSourceSizeIndicatorSettings(preferences);

        assertEquals(500, settings.warningThreshold());
        assertEquals(800, settings.criticalThreshold());

        settings.setWarningThreshold(600);
        settings.setCriticalThreshold(950);
        UmlClassSourceSizeIndicatorSettings reopened = new UmlClassSourceSizeIndicatorSettings(preferences);

        assertEquals(600, reopened.warningThreshold());
        assertEquals(950, reopened.criticalThreshold());
    }

    @Test
    void shouldKeepWarningStrictlyBelowCriticalWhenUserCrossesThresholds() {
        UmlClassSourceSizeIndicatorSettings settings = new UmlClassSourceSizeIndicatorSettings(preferences);

        settings.setWarningThreshold(900);
        assertEquals(900, settings.warningThreshold());
        assertEquals(901, settings.criticalThreshold());

        settings.setCriticalThreshold(400);
        assertEquals(399, settings.warningThreshold());
        assertEquals(400, settings.criticalThreshold());
    }
}
