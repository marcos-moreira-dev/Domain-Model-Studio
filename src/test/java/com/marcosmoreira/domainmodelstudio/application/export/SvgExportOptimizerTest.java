package com.marcosmoreira.domainmodelstudio.application.export;

import static org.junit.jupiter.api.Assertions.assertFalse;
import static org.junit.jupiter.api.Assertions.assertTrue;

import org.junit.jupiter.api.Test;

class SvgExportOptimizerTest {

    private final SvgExportOptimizer optimizer = new SvgExportOptimizer();

    @Test
    void shouldRemoveDocumentNoiseWithoutChangingVisibleTextOrAttributes() {
        String source = """
                <?xml version="1.0" encoding="UTF-8"?>
                <!-- comentario prescindible -->
                <svg xmlns="http://www.w3.org/2000/svg" width="100" height="80">
                  <g class="module">
                    <text x="10" y="20">Cliente principal</text>
                    <rect x="10" y="30" width="80" height="40" />
                  </g>
                </svg>
                """;

        String optimized = optimizer.optimize(source);

        assertTrue(optimized.length() < source.length());
        assertFalse(optimized.contains("comentario prescindible"));
        assertTrue(optimized.contains(">Cliente principal</text>"));
        assertTrue(optimized.contains("width=\"80\""));
        assertTrue(optimized.startsWith("<?xml"));
    }
}
