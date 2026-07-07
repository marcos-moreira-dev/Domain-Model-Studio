package com.marcosmoreira.domainmodelstudio.application.visual;

import static org.junit.jupiter.api.Assertions.assertEquals;

import org.junit.jupiter.api.Test;

class Tanda075SemanticZoomComfortPolicyTest {

    @Test
    void classesStayDetailedFurtherOutBeforeSemanticCompaction() {
        UmlClassSemanticZoomPolicy policy = new UmlClassSemanticZoomPolicy();

        assertEquals(UmlClassSemanticZoomLevel.DETAIL, policy.levelFor(0.70));
        assertEquals(UmlClassSemanticZoomLevel.STRUCTURE, policy.levelFor(0.50));
        assertEquals(UmlClassSemanticZoomLevel.OVERVIEW, policy.levelFor(0.30));
    }
}
