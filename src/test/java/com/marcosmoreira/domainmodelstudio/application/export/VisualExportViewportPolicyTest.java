package com.marcosmoreira.domainmodelstudio.application.export;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertThrows;
import static org.junit.jupiter.api.Assertions.assertTrue;

import java.io.IOException;
import org.junit.jupiter.api.Test;

class VisualExportViewportPolicyTest {

    @Test
    void viewportShouldAddDocumentaryPaddingAroundContent() {
        VisualExportViewportPolicy policy = new VisualExportViewportPolicy(48.0, 1024L * 1024L);

        VisualExportViewport viewport = policy.viewportFor(100.0, 200.0, 300.0, 150.0);

        assertEquals(52.0, viewport.minX());
        assertEquals(152.0, viewport.minY());
        assertEquals(396.0, viewport.width());
        assertEquals(246.0, viewport.height());
        assertEquals(396, viewport.pixelWidth());
        assertEquals(246, viewport.pixelHeight());
    }

    @Test
    void hugePngShouldBeRejectedWithActionableSvgAdvice() {
        VisualExportViewportPolicy policy = new VisualExportViewportPolicy(48.0, 1_000L);

        IOException exception = assertThrows(IOException.class, () -> policy.assertReasonableSnapshotSize(1000, 1000));

        assertTrue(exception.getMessage().contains("usa SVG"));
    }
}
