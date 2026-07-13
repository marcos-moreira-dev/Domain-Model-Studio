package com.marcosmoreira.domainmodelstudio.presentation.statusbar;

import static org.junit.jupiter.api.Assertions.assertFalse;
import static org.junit.jupiter.api.Assertions.assertTrue;

import java.nio.file.Files;
import java.nio.file.Path;
import org.junit.jupiter.api.Test;

class FocusModeToneSourceTest {

    @Test
    void activeFocusModeUsesAQuietSlatePalette() throws Exception {
        String css = Files.readString(Path.of("src/main/resources/css/statusbar.css"));

        assertTrue(css.contains("#eef3f7"));
        assertTrue(css.contains("#607f9b"));
        assertFalse(css.contains("-fx-background-color: #2f6fa9"));
    }
}
