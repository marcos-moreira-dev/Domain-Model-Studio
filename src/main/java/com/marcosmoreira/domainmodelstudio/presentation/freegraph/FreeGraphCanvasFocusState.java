package com.marcosmoreira.domainmodelstudio.presentation.freegraph;

import com.marcosmoreira.domainmodelstudio.domain.freegraph.FreeGraphEdge;
import com.marcosmoreira.domainmodelstudio.presentation.interactivecanvas.CanvasNodeEmphasis;
import java.util.LinkedHashSet;
import java.util.List;
import java.util.Set;

/** Proyección efímera de la vecindad directa de un nodo de Grafo libre. */
final class FreeGraphCanvasFocusState {
    private String focusId = "";
    private Set<String> nodeIds = Set.of();
    private Set<String> edgeIds = Set.of();

    void update(boolean enabled, String selectedId, List<FreeGraphEdge> edges) {
        focusId = normalize(selectedId);
        if (!enabled || focusId.isBlank()) {
            clear();
            return;
        }
        Set<String> adjacentNodes = new LinkedHashSet<>();
        Set<String> adjacentEdges = new LinkedHashSet<>();
        adjacentNodes.add(focusId);
        for (FreeGraphEdge edge : edges == null ? List.<FreeGraphEdge>of() : edges) {
            if (focusId.equals(edge.sourceNodeId()) || focusId.equals(edge.targetNodeId())) {
                adjacentNodes.add(edge.sourceNodeId());
                adjacentNodes.add(edge.targetNodeId());
                adjacentEdges.add(edge.id());
            }
        }
        nodeIds = Set.copyOf(adjacentNodes);
        edgeIds = Set.copyOf(adjacentEdges);
    }

    double nodeOpacity(String id) { return available() && !nodeIds.contains(normalize(id)) ? 0.20 : 1.0; }
    double edgeOpacity(String id) { return available() && !edgeIds.contains(normalize(id)) ? 0.12 : 1.0; }
    CanvasNodeEmphasis emphasis(String id) {
        String normalized = normalize(id);
        if (!available()) return CanvasNodeEmphasis.NONE;
        if (focusId.equals(normalized)) return CanvasNodeEmphasis.PRIMARY;
        return nodeIds.contains(normalized) ? CanvasNodeEmphasis.ADJACENT : CanvasNodeEmphasis.NONE;
    }
    String fingerprint() { return focusId + '|' + nodeIds + '|' + edgeIds; }
    private boolean available() { return !focusId.isBlank(); }
    private void clear() { focusId = ""; nodeIds = Set.of(); edgeIds = Set.of(); }
    private static String normalize(String value) { return value == null ? "" : value.strip(); }
}
