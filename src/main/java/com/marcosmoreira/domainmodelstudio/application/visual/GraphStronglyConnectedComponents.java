package com.marcosmoreira.domainmodelstudio.application.visual;

import java.util.*;

/** Tarjan determinista para condensar ciclos antes de asignar niveles. */
final class GraphStronglyConnectedComponents {
    private final Map<String, List<String>> outgoing;
    private final Map<String, Integer> index = new HashMap<>();
    private final Map<String, Integer> low = new HashMap<>();
    private final Deque<String> stack = new ArrayDeque<>();
    private final Set<String> onStack = new HashSet<>();
    private final List<List<String>> components = new ArrayList<>();
    private int nextIndex;

    GraphStronglyConnectedComponents(Set<String> nodeIds, List<GraphLayoutEdge> edges) {
        Map<String, List<String>> mutable = new TreeMap<>();
        nodeIds.stream().sorted().forEach(id -> mutable.put(id, new ArrayList<>()));
        for (GraphLayoutEdge edge : edges) {
            if (!edge.directed() || !mutable.containsKey(edge.sourceId()) || !mutable.containsKey(edge.targetId())) continue;
            mutable.get(edge.sourceId()).add(edge.targetId());
        }
        mutable.values().forEach(list -> list.sort(String::compareTo));
        outgoing = Map.copyOf(mutable);
    }

    Map<String, Integer> componentByNode() {
        outgoing.keySet().stream().sorted().filter(id -> !index.containsKey(id)).forEach(this::visit);
        Map<String, Integer> result = new HashMap<>();
        for (int component = 0; component < components.size(); component++) {
            for (String id : components.get(component)) result.put(id, component);
        }
        return Map.copyOf(result);
    }

    private void visit(String node) {
        index.put(node, nextIndex); low.put(node, nextIndex++); stack.push(node); onStack.add(node);
        for (String target : outgoing.getOrDefault(node, List.of())) {
            if (!index.containsKey(target)) {
                visit(target);
                low.put(node, Math.min(low.get(node), low.get(target)));
            } else if (onStack.contains(target)) {
                low.put(node, Math.min(low.get(node), index.get(target)));
            }
        }
        if (!low.get(node).equals(index.get(node))) return;
        List<String> component = new ArrayList<>();
        String current;
        do { current = stack.pop(); onStack.remove(current); component.add(current); } while (!current.equals(node));
        component.sort(String::compareTo); components.add(List.copyOf(component));
    }
}
