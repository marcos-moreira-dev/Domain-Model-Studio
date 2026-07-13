package com.marcosmoreira.domainmodelstudio.presentation.interactivecanvas;

import static org.junit.jupiter.api.Assertions.*;
import org.junit.jupiter.api.Test;

class SpecializedCanvasVirtualizationSettingsTest {
    @Test void specializedCanvasesVirtualizeLargeModelsWithViewportPreload() {
        CanvasVirtualizationSettings settings = CanvasVirtualizationSettings.specializedCanvasDefaults();
        assertFalse(settings.shouldVirtualize(70, 70));
        assertTrue(settings.shouldVirtualize(80, 80));
        assertTrue(settings.preloadMargin() >= 360.0);
        assertTrue(settings.balancedNodeLimit() < 150);
        assertTrue(settings.detailConnectorLimit() >= settings.balancedConnectorLimit());
    }
}
