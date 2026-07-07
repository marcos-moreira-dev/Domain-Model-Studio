package com.marcosmoreira.domainmodelstudio.application.export;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertFalse;
import static org.junit.jupiter.api.Assertions.assertTrue;

import org.junit.jupiter.api.Test;

class Tanda074ProfessionalGiantExportPlannerTest {

    @Test
    void giantRasterShouldRecommendSvgAndMultipageDelivery() {
        ProfessionalGiantDiagramExportPlanner planner = new ProfessionalGiantDiagramExportPlanner();

        ProfessionalGiantDiagramExportPlan plan = planner.plan(
                42_000.0, 18_000.0, 6.0,
                ProfessionalExportPreset.PRINT,
                ProfessionalExportFormat.PNG);

        assertEquals(ProfessionalExportFormat.SVG, plan.recommendedFormat());
        assertTrue(plan.vectorFirst());
        assertTrue(plan.recommendsDifferentFormat());
        assertTrue(plan.pageCount() > 1);
        assertTrue(plan.mosaicTileCount() > 1);
        assertFalse(plan.warnings().isEmpty());
    }

    @Test
    void readablePresentationRasterCanRemainPngButStillPlansPages() {
        ProfessionalGiantDiagramExportPlanner planner = new ProfessionalGiantDiagramExportPlanner();

        ProfessionalGiantDiagramExportPlan plan = planner.plan(
                1600.0, 900.0, 12.0,
                ProfessionalExportPreset.PRESENTATION,
                ProfessionalExportFormat.PNG);

        assertEquals(ProfessionalExportFormat.PNG, plan.recommendedFormat());
        assertFalse(plan.vectorFirst());
        assertTrue(plan.rasterLegible());
        assertEquals(1, plan.pageCount());
    }

    @Test
    void illegibleTextShouldTriggerVectorFirstEvenWhenRasterFitsMemory() {
        ProfessionalGiantDiagramExportPlanner planner = new ProfessionalGiantDiagramExportPlanner();

        ProfessionalGiantDiagramExportPlan plan = planner.plan(
                2200.0, 1200.0, 4.0,
                ProfessionalExportPreset.PRESENTATION,
                ProfessionalExportFormat.PNG);

        assertEquals(ProfessionalExportFormat.SVG, plan.recommendedFormat());
        assertTrue(plan.vectorFirst());
        assertFalse(plan.rasterLegible());
        assertTrue(plan.warnings().stream().anyMatch(text -> text.contains("texto mínimo")));
    }
}
