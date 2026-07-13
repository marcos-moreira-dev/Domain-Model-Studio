package com.marcosmoreira.domainmodelstudio.presentation.freegraph;

import static org.junit.jupiter.api.Assertions.assertEquals;

import com.marcosmoreira.domainmodelstudio.domain.freegraph.FreeGraphEdge;
import com.marcosmoreira.domainmodelstudio.presentation.interactivecanvas.CanvasNodeEmphasis;
import java.util.List;
import org.junit.jupiter.api.Test;

class FreeGraphCanvasFocusStateTest {

    @Test
    void focusesOnlySelectedNodeItsDirectNeighborsAndIncidentEdges() {
        FreeGraphCanvasFocusState focus = new FreeGraphCanvasFocusState();
        focus.update(true, "b", List.of(
                FreeGraphEdge.directed("ab", "a", "b", ""),
                FreeGraphEdge.directed("bc", "b", "c", ""),
                FreeGraphEdge.directed("cd", "c", "d", "")));

        assertEquals(CanvasNodeEmphasis.PRIMARY, focus.emphasis("b"));
        assertEquals(CanvasNodeEmphasis.ADJACENT, focus.emphasis("a"));
        assertEquals(CanvasNodeEmphasis.ADJACENT, focus.emphasis("c"));
        assertEquals(CanvasNodeEmphasis.NONE, focus.emphasis("d"));
        assertEquals(0.20, focus.nodeOpacity("d"));
        assertEquals(1.0, focus.edgeOpacity("ab"));
        assertEquals(0.12, focus.edgeOpacity("cd"));
    }

    @Test
    void disabledFocusDoesNotDimTheGraph() {
        FreeGraphCanvasFocusState focus = new FreeGraphCanvasFocusState();
        focus.update(false, "b", List.of(FreeGraphEdge.directed("ab", "a", "b", "")));
        assertEquals(CanvasNodeEmphasis.NONE, focus.emphasis("b"));
        assertEquals(1.0, focus.nodeOpacity("z"));
        assertEquals(1.0, focus.edgeOpacity("unknown"));
    }
}
