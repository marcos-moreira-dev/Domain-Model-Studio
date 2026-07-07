package com.marcosmoreira.domainmodelstudio.application.visual;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertThrows;

import org.junit.jupiter.api.Test;

class Tanda056SemanticZoomPolicyTest {

    private final UmlClassSemanticZoomPolicy policy = new UmlClassSemanticZoomPolicy();

    @Test
    void mapsZoomToThreeStableSemanticLevels() {
        assertEquals(UmlClassSemanticZoomLevel.OVERVIEW, policy.levelFor(0.20));
        assertEquals(UmlClassSemanticZoomLevel.OVERVIEW,
                policy.levelFor(UmlClassSemanticZoomPolicy.OVERVIEW_MAX_ZOOM));
        assertEquals(UmlClassSemanticZoomLevel.STRUCTURE, policy.levelFor(0.60));
        assertEquals(UmlClassSemanticZoomLevel.DETAIL,
                policy.levelFor(UmlClassSemanticZoomPolicy.DETAIL_MIN_ZOOM));
        assertEquals(UmlClassSemanticZoomLevel.DETAIL, policy.levelFor(1.40));
    }

    @Test
    void rejectsInvalidZoom() {
        assertThrows(IllegalArgumentException.class, () -> policy.levelFor(0.0));
        assertThrows(IllegalArgumentException.class, () -> policy.levelFor(Double.NaN));
    }
}
