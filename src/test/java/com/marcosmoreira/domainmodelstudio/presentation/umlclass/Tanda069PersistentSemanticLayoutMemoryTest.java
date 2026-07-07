package com.marcosmoreira.domainmodelstudio.presentation.umlclass;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertFalse;
import static org.junit.jupiter.api.Assertions.assertTrue;

import com.marcosmoreira.domainmodelstudio.application.visual.UmlClassSemanticZoomLevel;
import com.marcosmoreira.domainmodelstudio.domain.layout.NodeLayout;
import com.marcosmoreira.domainmodelstudio.domain.umlclass.UmlClassKind;
import com.marcosmoreira.domainmodelstudio.domain.umlclass.UmlClassNode;
import com.marcosmoreira.domainmodelstudio.domain.umlclass.UmlModuleGroup;
import com.marcosmoreira.domainmodelstudio.domain.umlclass.UmlVisibility;
import java.util.List;
import java.util.concurrent.atomic.AtomicLong;
import org.junit.jupiter.api.Test;

class Tanda069PersistentSemanticLayoutMemoryTest {

    @Test
    void levelCacheReturnsToPredictableGeometryWithoutGlobalRelayout() {
        AtomicLong clock = new AtomicLong(1_000_000_000L);
        UmlClassSemanticLayoutMemory memory = new UmlClassSemanticLayoutMemory(clock::get, 100L);
        UmlClassNode node = node("service", "sales");
        NodeLayout base = NodeLayout.at("uml-class:service", 120, 240, 320, 180);

        NodeLayout detailBefore = memory.classLayout(node, base, null, UmlClassSemanticZoomLevel.DETAIL);
        memory.beginTransition(UmlClassSemanticZoomLevel.DETAIL, UmlClassSemanticZoomLevel.STRUCTURE);
        clock.addAndGet(101L);
        NodeLayout structure = memory.classLayout(node, base, null, UmlClassSemanticZoomLevel.STRUCTURE);
        memory.beginTransition(UmlClassSemanticZoomLevel.STRUCTURE, UmlClassSemanticZoomLevel.DETAIL);
        clock.addAndGet(101L);
        NodeLayout detailAfter = memory.classLayout(node, base, null, UmlClassSemanticZoomLevel.DETAIL);

        assertTrue(structure.height() < detailBefore.height());
        assertGeometry(detailBefore, detailAfter);
        assertFalse(memory.transitionActive());
    }

    @Test
    void expandingPreviouslyAggregatedClassStartsFromModuleAnchorAndEndsAtTarget() {
        AtomicLong clock = new AtomicLong(2_000_000_000L);
        UmlClassSemanticLayoutMemory memory = new UmlClassSemanticLayoutMemory(clock::get, 1_000L);
        UmlModuleGroup module = module("sales");
        UmlClassNode node = node("service", "sales");
        NodeLayout moduleBase = NodeLayout.at("uml-module:sales", 100, 100, 600, 400);
        NodeLayout classBase = NodeLayout.at("uml-class:service", 520, 360, 260, 150);

        NodeLayout collapsed = memory.moduleLayout(module, moduleBase, true, UmlClassSemanticZoomLevel.OVERVIEW);
        memory.beginTransition(UmlClassSemanticZoomLevel.OVERVIEW, UmlClassSemanticZoomLevel.DETAIL);
        NodeLayout atStart = memory.classLayout(node, classBase, moduleBase, UmlClassSemanticZoomLevel.DETAIL);
        clock.addAndGet(1_001L);
        NodeLayout atEnd = memory.classLayout(node, classBase, moduleBase, UmlClassSemanticZoomLevel.DETAIL);

        double collapsedCenterX = collapsed.x() + collapsed.width() / 2.0;
        double startCenterX = atStart.x() + atStart.width() / 2.0;
        assertEquals(collapsedCenterX, startCenterX, 0.001);
        assertGeometry(classBase, atEnd);
    }

    @Test
    void changedBaseLayoutInvalidatesOnlyAffectedSemanticElement() {
        AtomicLong clock = new AtomicLong(3_000_000_000L);
        UmlClassSemanticLayoutMemory memory = new UmlClassSemanticLayoutMemory(clock::get, 100L);
        UmlClassNode moved = node("moved", "sales");
        UmlClassNode stable = node("stable", "sales");
        NodeLayout movedBefore = NodeLayout.at("uml-class:moved", 50, 60, 280, 140);
        NodeLayout stableBase = NodeLayout.at("uml-class:stable", 400, 60, 280, 140);
        memory.classLayout(moved, movedBefore, null, UmlClassSemanticZoomLevel.DETAIL);
        NodeLayout stableBefore = memory.classLayout(stable, stableBase, null, UmlClassSemanticZoomLevel.DETAIL);

        NodeLayout movedAfter = NodeLayout.at("uml-class:moved", 250, 310, 280, 140);
        NodeLayout updated = memory.classLayout(moved, movedAfter, null, UmlClassSemanticZoomLevel.DETAIL);
        NodeLayout stableAfter = memory.classLayout(stable, stableBase, null, UmlClassSemanticZoomLevel.DETAIL);

        assertGeometry(movedAfter, updated);
        assertGeometry(stableBefore, stableAfter);
    }

    @Test
    void manualExpansionInSameLevelRecomputesModuleFootprintAroundStableCenter() {
        AtomicLong clock = new AtomicLong(4_000_000_000L);
        UmlClassSemanticLayoutMemory memory = new UmlClassSemanticLayoutMemory(clock::get, 100L);
        UmlModuleGroup module = module("sales");
        NodeLayout base = NodeLayout.at("uml-module:sales", 80, 120, 700, 500);

        NodeLayout collapsed = memory.moduleLayout(module, base, true, UmlClassSemanticZoomLevel.OVERVIEW);
        NodeLayout expanded = memory.moduleLayout(module, base, false, UmlClassSemanticZoomLevel.OVERVIEW);

        assertTrue(collapsed.width() < expanded.width());
        assertEquals(base.x() + base.width() / 2.0, collapsed.x() + collapsed.width() / 2.0, 0.001);
        assertGeometry(base, expanded);
    }

    private static void assertGeometry(NodeLayout expected, NodeLayout actual) {
        assertEquals(expected.x(), actual.x(), 0.001);
        assertEquals(expected.y(), actual.y(), 0.001);
        assertEquals(expected.width(), actual.width(), 0.001);
        assertEquals(expected.height(), actual.height(), 0.001);
    }

    private static UmlModuleGroup module(String id) {
        return new UmlModuleGroup(id, id, id, "", "Source root: backend");
    }

    private static UmlClassNode node(String id, String moduleId) {
        return new UmlClassNode(id, moduleId, id, "com.acme", UmlClassKind.CLASS,
                UmlVisibility.PUBLIC, "", "", List.of(), "");
    }
}
