package com.marcosmoreira.domainmodelstudio.application.visual;

import java.util.ArrayDeque;
import java.util.ArrayList;
import java.util.HashMap;
import java.util.HashSet;
import java.util.LinkedHashMap;
import java.util.List;
import java.util.Map;
import java.util.Set;

/** Tarjan determinista para aislar ciclos antes del layout jerárquico. */
final class UmlClassStronglyConnectedComponentsPolicy {

    Result analyze(UmlClassSemanticDirectedGraph graph) {
        TarjanState state = new TarjanState(graph);
        for (String id : graph.nodeIds()) {
            if (!state.indexById.containsKey(id)) strongConnect(id, state);
        }
        List<List<String>> orderedComponents = state.components.stream()
                .map(component -> component.stream().sorted(graph.nodeOrder()).toList())
                .sorted((left, right) -> graph.nodeOrder().compare(left.getFirst(), right.getFirst()))
                .toList();

        ArrayList<UmlClassSemanticComponent> components = new ArrayList<>();
        LinkedHashMap<String, String> componentByClass = new LinkedHashMap<>();
        for (List<String> members : orderedComponents) {
            String componentId = stableComponentId(members);
            boolean cyclic = members.size() > 1 || graph.hasSelfLoop(members.getFirst());
            UmlClassSemanticComponent component = new UmlClassSemanticComponent(componentId, members, cyclic);
            components.add(component);
            members.forEach(classId -> componentByClass.put(classId, componentId));
        }
        return new Result(components, componentByClass);
    }

    private void strongConnect(String id, TarjanState state) {
        int index = state.nextIndex++;
        state.indexById.put(id, index);
        state.lowLinkById.put(id, index);
        state.stack.push(id);
        state.onStack.add(id);

        for (String target : state.graph.outgoing(id)) {
            if (!state.indexById.containsKey(target)) {
                strongConnect(target, state);
                state.lowLinkById.put(id, Math.min(state.lowLinkById.get(id), state.lowLinkById.get(target)));
            } else if (state.onStack.contains(target)) {
                state.lowLinkById.put(id, Math.min(state.lowLinkById.get(id), state.indexById.get(target)));
            }
        }

        if (state.lowLinkById.get(id).equals(state.indexById.get(id))) {
            ArrayList<String> component = new ArrayList<>();
            String member;
            do {
                member = state.stack.pop();
                state.onStack.remove(member);
                component.add(member);
            } while (!member.equals(id));
            state.components.add(component);
        }
    }

    private static String stableComponentId(List<String> members) {
        return "scc:" + members.getFirst();
    }

    record Result(List<UmlClassSemanticComponent> components, Map<String, String> componentIdByClassId) {
        Result {
            components = List.copyOf(components == null ? List.of() : components);
            componentIdByClassId = Map.copyOf(componentIdByClassId == null ? Map.of() : componentIdByClassId);
        }
    }

    private static final class TarjanState {
        private final UmlClassSemanticDirectedGraph graph;
        private final Map<String, Integer> indexById = new HashMap<>();
        private final Map<String, Integer> lowLinkById = new HashMap<>();
        private final ArrayDeque<String> stack = new ArrayDeque<>();
        private final Set<String> onStack = new HashSet<>();
        private final List<List<String>> components = new ArrayList<>();
        private int nextIndex;

        private TarjanState(UmlClassSemanticDirectedGraph graph) { this.graph = graph; }
    }
}
