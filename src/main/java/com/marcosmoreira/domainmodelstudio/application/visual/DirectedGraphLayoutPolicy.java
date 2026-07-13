package com.marcosmoreira.domainmodelstudio.application.visual;

import com.marcosmoreira.domainmodelstudio.domain.freegraph.*;
import java.util.*;

/** Distribución por niveles para grafos dirigidos; los ciclos permanecen en el mismo bloque estable. */
public final class DirectedGraphLayoutPolicy {
    public Map<String, ForceDirectedGraphLayoutPolicy.Position> positions(FreeGraphDocument document) {
        List<FreeGraphNode> nodes = document.nodes().stream().sorted(Comparator.comparing(FreeGraphNode::id)).toList();
        Map<String, Integer> indegree = new LinkedHashMap<>();
        Map<String, List<String>> outgoing = new LinkedHashMap<>();
        nodes.forEach(node -> { indegree.put(node.id(), 0); outgoing.put(node.id(), new ArrayList<>()); });
        for (FreeGraphEdge edge : document.edges()) {
            if (!indegree.containsKey(edge.sourceNodeId()) || !indegree.containsKey(edge.targetNodeId())) continue;
            outgoing.get(edge.sourceNodeId()).add(edge.targetNodeId());
            indegree.computeIfPresent(edge.targetNodeId(), (id, value) -> value + 1);
        }
        ArrayDeque<String> queue = new ArrayDeque<>();
        indegree.forEach((id, degree) -> { if (degree == 0) queue.add(id); });
        Map<String, Integer> level = new LinkedHashMap<>();
        queue.forEach(id -> level.put(id, 0));
        while (!queue.isEmpty()) {
            String source = queue.removeFirst();
            for (String target : outgoing.getOrDefault(source, List.of())) {
                level.merge(target, level.get(source) + 1, Math::max);
                int remaining = indegree.computeIfPresent(target, (id, value) -> value - 1);
                if (remaining == 0) queue.addLast(target);
            }
        }
        int cycleLevel = level.values().stream().mapToInt(Integer::intValue).max().orElse(-1) + 1;
        nodes.forEach(node -> level.putIfAbsent(node.id(), cycleLevel));
        Map<Integer, List<String>> layers = new TreeMap<>();
        nodes.forEach(node -> layers.computeIfAbsent(level.get(node.id()), ignored -> new ArrayList<>()).add(node.id()));
        Map<String, ForceDirectedGraphLayoutPolicy.Position> result = new LinkedHashMap<>();
        layers.forEach((depth, ids) -> {
            ids.sort(String::compareTo);
            for (int row = 0; row < ids.size(); row++) {
                result.put(ids.get(row), new ForceDirectedGraphLayoutPolicy.Position(90.0 + depth * 340.0, 80.0 + row * 190.0));
            }
        });
        return Map.copyOf(result);
    }
}
