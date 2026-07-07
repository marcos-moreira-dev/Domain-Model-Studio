package com.marcosmoreira.domainmodelstudio.application.visual;

import java.util.List;
import java.util.Map;

/** Resultado auditable de SCC + condensación DAG para layout UML semántico. */
public record UmlClassSemanticCondensationPlan(
        List<UmlClassSemanticComponent> components,
        Map<String, String> componentIdByClassId,
        List<UmlClassSemanticComponentEdge> edges,
        List<String> topologicalComponentOrder
) {
    public UmlClassSemanticCondensationPlan {
        components = List.copyOf(components == null ? List.of() : components);
        componentIdByClassId = Map.copyOf(componentIdByClassId == null ? Map.of() : componentIdByClassId);
        edges = List.copyOf(edges == null ? List.of() : edges);
        topologicalComponentOrder = List.copyOf(topologicalComponentOrder == null ? List.of() : topologicalComponentOrder);
    }

    public List<String> cyclicComponentIds() {
        return components.stream().filter(UmlClassSemanticComponent::cyclic).map(UmlClassSemanticComponent::id).toList();
    }
}
