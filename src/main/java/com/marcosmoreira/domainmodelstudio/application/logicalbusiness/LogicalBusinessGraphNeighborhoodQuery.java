package com.marcosmoreira.domainmodelstudio.application.logicalbusiness;

import com.marcosmoreira.domainmodelstudio.domain.logicalbusinessgraph.LogicalBusinessGraphDocument;
import com.marcosmoreira.domainmodelstudio.domain.logicalbusinessgraph.LogicalBusinessGraphEdge;
import java.util.LinkedHashSet;
import java.util.Objects;
import java.util.Set;

/** Obtiene la vecindad directa, entrante y saliente, de un nodo del grafo lógico. */
public final class LogicalBusinessGraphNeighborhoodQuery {

    public Neighborhood find(LogicalBusinessGraphDocument document, String selectedCode) {
        String focus = Objects.toString(selectedCode, "").strip().toUpperCase();
        if (document == null || focus.isBlank() || document.nodeByCode(focus).isEmpty()) return Neighborhood.empty();
        Set<String> nodes = new LinkedHashSet<>();
        Set<String> edges = new LinkedHashSet<>();
        nodes.add(focus);
        for (LogicalBusinessGraphEdge edge : document.edges()) {
            if (!edge.sourceCode().equals(focus) && !edge.targetCode().equals(focus)) continue;
            nodes.add(edge.sourceCode());
            nodes.add(edge.targetCode());
            edges.add(edge.id());
        }
        return new Neighborhood(focus, nodes, edges);
    }

    public record Neighborhood(String focusCode, Set<String> nodeCodes, Set<String> edgeIds) {
        public Neighborhood {
            focusCode = Objects.toString(focusCode, "").strip().toUpperCase();
            nodeCodes = Set.copyOf(nodeCodes == null ? Set.of() : nodeCodes);
            edgeIds = Set.copyOf(edgeIds == null ? Set.of() : edgeIds);
        }
        public static Neighborhood empty() { return new Neighborhood("", Set.of(), Set.of()); }
        public boolean available() { return !focusCode.isBlank() && nodeCodes.contains(focusCode); }
        public boolean adjacent(String code) { return available() && nodeCodes.contains(normalize(code)) && !focusCode.equals(normalize(code)); }
        private static String normalize(String value) { return Objects.toString(value, "").strip().toUpperCase(); }
    }
}
