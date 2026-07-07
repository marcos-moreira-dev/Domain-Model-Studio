package com.marcosmoreira.domainmodelstudio.presentation.interactivecanvas;

import java.util.ArrayDeque;
import java.util.ArrayList;
import java.util.Deque;
import java.util.List;

/** Cola FIFO acotable por pulso; recibe elementos ya priorizados por viewport. */
final class CanvasProgressiveRenderQueue {
    private final Deque<InteractiveCanvasNode> nodes;
    private final Deque<InteractiveCanvasConnector> connectors;

    CanvasProgressiveRenderQueue(
            List<InteractiveCanvasNode> prioritizedNodes,
            List<InteractiveCanvasConnector> prioritizedConnectors
    ) {
        nodes = new ArrayDeque<>(prioritizedNodes == null ? List.of() : prioritizedNodes);
        connectors = new ArrayDeque<>(prioritizedConnectors == null ? List.of() : prioritizedConnectors);
    }

    List<InteractiveCanvasNode> drainNodes(int maximum) {
        return drain(nodes, maximum);
    }

    List<InteractiveCanvasConnector> drainConnectors(int maximum) {
        return drain(connectors, maximum);
    }

    boolean hasNodes() {
        return !nodes.isEmpty();
    }

    boolean empty() {
        return nodes.isEmpty() && connectors.isEmpty();
    }

    int remaining() {
        return nodes.size() + connectors.size();
    }

    private static <T> List<T> drain(Deque<T> queue, int maximum) {
        int limit = Math.max(0, maximum);
        List<T> result = new ArrayList<>(Math.min(limit, queue.size()));
        while (result.size() < limit && !queue.isEmpty()) {
            result.add(queue.removeFirst());
        }
        return List.copyOf(result);
    }
}
