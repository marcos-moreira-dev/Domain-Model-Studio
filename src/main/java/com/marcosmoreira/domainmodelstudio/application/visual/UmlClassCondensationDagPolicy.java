package com.marcosmoreira.domainmodelstudio.application.visual;

import java.util.ArrayList;
import java.util.Comparator;
import java.util.HashMap;
import java.util.LinkedHashMap;
import java.util.LinkedHashSet;
import java.util.List;
import java.util.Map;
import java.util.PriorityQueue;
import java.util.Set;

/** Colapsa SCC y produce un DAG con orden topológico determinista. */
final class UmlClassCondensationDagPolicy {

    UmlClassSemanticCondensationPlan condense(
            UmlClassSemanticDirectedGraph graph,
            UmlClassStronglyConnectedComponentsPolicy.Result scc
    ) {
        Map<String, UmlClassSemanticComponent> componentById = new HashMap<>();
        scc.components().forEach(component -> componentById.put(component.id(), component));
        Comparator<String> componentOrder = Comparator
                .comparing((String id) -> componentById.get(id).classIds().getFirst(), graph.nodeOrder());

        LinkedHashSet<UmlClassSemanticComponentEdge> edgeSet = new LinkedHashSet<>();
        for (String sourceClassId : graph.nodeIds()) {
            String sourceComponentId = scc.componentIdByClassId().get(sourceClassId);
            for (String targetClassId : graph.outgoing(sourceClassId)) {
                String targetComponentId = scc.componentIdByClassId().get(targetClassId);
                if (sourceComponentId != null && targetComponentId != null && !sourceComponentId.equals(targetComponentId)) {
                    edgeSet.add(new UmlClassSemanticComponentEdge(sourceComponentId, targetComponentId));
                }
            }
        }
        List<UmlClassSemanticComponentEdge> edges = edgeSet.stream()
                .sorted(Comparator.comparing(UmlClassSemanticComponentEdge::sourceComponentId, componentOrder)
                        .thenComparing(UmlClassSemanticComponentEdge::targetComponentId, componentOrder))
                .toList();
        List<String> topological = topologicalOrder(scc.components(), edges, componentOrder);
        return new UmlClassSemanticCondensationPlan(
                scc.components(), scc.componentIdByClassId(), edges, topological);
    }

    private static List<String> topologicalOrder(
            List<UmlClassSemanticComponent> components,
            List<UmlClassSemanticComponentEdge> edges,
            Comparator<String> order
    ) {
        LinkedHashMap<String, Integer> incoming = new LinkedHashMap<>();
        LinkedHashMap<String, Set<String>> outgoing = new LinkedHashMap<>();
        components.stream().map(UmlClassSemanticComponent::id).sorted(order).forEach(id -> {
            incoming.put(id, 0);
            outgoing.put(id, new LinkedHashSet<>());
        });
        for (UmlClassSemanticComponentEdge edge : edges) {
            if (outgoing.get(edge.sourceComponentId()).add(edge.targetComponentId())) {
                incoming.merge(edge.targetComponentId(), 1, Integer::sum);
            }
        }
        PriorityQueue<String> ready = new PriorityQueue<>(order);
        incoming.forEach((id, count) -> { if (count == 0) ready.add(id); });
        ArrayList<String> result = new ArrayList<>();
        while (!ready.isEmpty()) {
            String id = ready.remove();
            result.add(id);
            outgoing.getOrDefault(id, Set.of()).stream().sorted(order).forEach(target -> {
                int next = incoming.merge(target, -1, Integer::sum);
                if (next == 0) ready.add(target);
            });
        }
        if (result.size() != components.size()) {
            components.stream().map(UmlClassSemanticComponent::id).filter(id -> !result.contains(id)).sorted(order).forEach(result::add);
        }
        return List.copyOf(result);
    }
}
