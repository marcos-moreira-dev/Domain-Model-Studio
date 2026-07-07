package com.marcosmoreira.domainmodelstudio.presentation.interactivecanvas;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertFalse;
import static org.junit.jupiter.api.Assertions.assertTrue;

import java.util.List;
import org.junit.jupiter.api.Test;

class Tanda075ProgressiveRenderQueueTest {

    @Test
    void queueShouldRespectPriorityOrderAndPulseBudgets() {
        List<InteractiveCanvasNode> nodes = List.of(
                InteractiveCanvasNode.of("near", "near", "class"),
                InteractiveCanvasNode.of("mid", "mid", "class"),
                InteractiveCanvasNode.of("far", "far", "class"));
        List<InteractiveCanvasConnector> connectors = List.of(
                InteractiveCanvasConnector.between("c1", "near", "mid", ""),
                InteractiveCanvasConnector.between("c2", "mid", "far", ""));
        CanvasProgressiveRenderQueue queue = new CanvasProgressiveRenderQueue(nodes, connectors);

        assertEquals(List.of("near", "mid"), queue.drainNodes(2).stream().map(InteractiveCanvasNode::id).toList());
        assertTrue(queue.hasNodes());
        assertEquals(List.of("far"), queue.drainNodes(2).stream().map(InteractiveCanvasNode::id).toList());
        assertFalse(queue.hasNodes());
        assertEquals(List.of("c1"), queue.drainConnectors(1).stream().map(InteractiveCanvasConnector::id).toList());
        assertEquals(1, queue.remaining());
        assertFalse(queue.empty());
        queue.drainConnectors(5);
        assertTrue(queue.empty());
    }
}
