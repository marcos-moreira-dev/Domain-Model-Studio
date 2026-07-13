package com.marcosmoreira.domainmodelstudio.application.visual;

import com.marcosmoreira.domainmodelstudio.domain.freegraph.*;
import java.util.*;

/** Empaqueta componentes desconectados en bandas para evitar islas superpuestas o excesivamente lejanas. */
public final class DisconnectedGraphPackingPolicy {
    public Map<String, ForceDirectedGraphLayoutPolicy.Position> pack(
            FreeGraphDocument document, Map<String, ForceDirectedGraphLayoutPolicy.Position> positions) {
        List<Set<String>> components = components(document);
        if (components.size() <= 1) return Map.copyOf(positions);
        Map<String, ForceDirectedGraphLayoutPolicy.Position> packed = new LinkedHashMap<>();
        double cursorX = 80.0;
        double cursorY = 80.0;
        double rowHeight = 0.0;
        int columns = Math.max(1, (int) Math.ceil(Math.sqrt(components.size())));
        for (int index = 0; index < components.size(); index++) {
            Set<String> component = components.get(index);
            Bounds bounds = bounds(component, positions);
            if (index > 0 && index % columns == 0) { cursorX = 80.0; cursorY += rowHeight + 340.0; rowHeight = 0.0; }
            for (String id : component) {
                var point = positions.get(id);
                packed.put(id, new ForceDirectedGraphLayoutPolicy.Position(
                        cursorX + point.x() - bounds.minX, cursorY + point.y() - bounds.minY));
            }
            cursorX += bounds.width() + 380.0;
            rowHeight = Math.max(rowHeight, bounds.height());
        }
        return Map.copyOf(packed);
    }

    private static List<Set<String>> components(FreeGraphDocument document) {
        Map<String, Set<String>> adjacent = new TreeMap<>();
        document.nodes().forEach(node -> adjacent.put(node.id(), new TreeSet<>()));
        document.edges().forEach(edge -> { adjacent.get(edge.sourceNodeId()).add(edge.targetNodeId()); adjacent.get(edge.targetNodeId()).add(edge.sourceNodeId()); });
        List<Set<String>> result = new ArrayList<>();
        Set<String> visited = new HashSet<>();
        for (String start : adjacent.keySet()) if (visited.add(start)) {
            Set<String> component = new LinkedHashSet<>();
            ArrayDeque<String> queue = new ArrayDeque<>(List.of(start));
            while (!queue.isEmpty()) { String id = queue.removeFirst(); component.add(id); for (String next : adjacent.get(id)) if (visited.add(next)) queue.addLast(next); }
            result.add(component);
        }
        return result;
    }

    private static Bounds bounds(Set<String> ids, Map<String, ForceDirectedGraphLayoutPolicy.Position> positions) {
        double minX = Double.POSITIVE_INFINITY, minY = Double.POSITIVE_INFINITY, maxX = 0.0, maxY = 0.0;
        for (String id : ids) { var p = positions.get(id); minX = Math.min(minX, p.x()); minY = Math.min(minY, p.y()); maxX = Math.max(maxX, p.x()); maxY = Math.max(maxY, p.y()); }
        return new Bounds(minX, minY, Math.max(180.0, maxX - minX), Math.max(120.0, maxY - minY));
    }
    private record Bounds(double minX, double minY, double width, double height) { }
}
