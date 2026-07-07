package com.marcosmoreira.domainmodelstudio.application.export;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertFalse;
import static org.junit.jupiter.api.Assertions.assertThrows;
import static org.junit.jupiter.api.Assertions.assertTrue;

import java.io.IOException;
import org.junit.jupiter.api.Test;

class RasterExportPlanningPolicyTest {

    @Test
    void smallRasterShouldKeepSingleImageAndRequestedScale() throws Exception {
        RasterExportPlanningPolicy policy = new RasterExportPlanningPolicy();

        RasterExportPlan plan = policy.plan(1200.0, 800.0, 1.0);

        assertEquals(RasterExportMode.SINGLE_IMAGE, plan.mode());
        assertEquals(1200, plan.pixelWidth());
        assertEquals(800, plan.pixelHeight());
        assertEquals(1.0, plan.effectiveScale(), 1.0e-9);
        assertFalse(plan.scaleAdjusted());
        assertEquals(1, plan.tileCount());
    }

    @Test
    void giantTallCanvasShouldScaleSafelyAndStreamByBoundedStrips() throws Exception {
        RasterExportPlanningPolicy policy = new RasterExportPlanningPolicy();

        RasterExportPlan plan = policy.plan(6314.0, 48898.0, 2.0);

        assertEquals(RasterExportMode.TILED_STREAMING, plan.mode());
        assertTrue(plan.scaleAdjusted());
        assertTrue(plan.effectiveScale() >= RasterExportPlanningPolicy.DEFAULT_MIN_EFFECTIVE_SCALE);
        assertTrue((long) plan.pixelWidth() * plan.pixelHeight()
                <= RasterExportPlanningPolicy.DEFAULT_MAX_OUTPUT_PIXELS + plan.pixelWidth() + plan.pixelHeight());
        assertTrue(plan.tileCount() > 1);
        assertTrue(plan.peakTileRawBytes() <= RasterExportPlanningPolicy.DEFAULT_TILE_RAW_BYTES);
    }

    @Test
    void absurdRasterShouldFailWithExplicitVectorFallback() {
        RasterExportPlanningPolicy policy = new RasterExportPlanningPolicy();

        IOException failure = assertThrows(IOException.class,
                () -> policy.plan(2_000_000.0, 2_000_000.0, 1.0));

        assertTrue(failure.getMessage().contains("SVG"));
    }
}
