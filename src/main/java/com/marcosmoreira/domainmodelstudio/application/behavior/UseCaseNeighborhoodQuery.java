package com.marcosmoreira.domainmodelstudio.application.behavior;

import com.marcosmoreira.domainmodelstudio.domain.behavior.BehaviorDiagramDocument;
import com.marcosmoreira.domainmodelstudio.domain.behavior.BehaviorEdge;
import com.marcosmoreira.domainmodelstudio.domain.behavior.BehaviorNode;
import com.marcosmoreira.domainmodelstudio.domain.behavior.BehaviorNodeKind;
import java.util.LinkedHashSet;
import java.util.Set;

/** Calcula la vecindad semántica directa de un caso de uso sin alterar el documento. */
public final class UseCaseNeighborhoodQuery {

    public Neighborhood find(BehaviorDiagramDocument document, String useCaseId) {
        if (document == null || useCaseId == null || useCaseId.isBlank()) return Neighborhood.empty();
        BehaviorNode selected = document.nodes().stream()
                .filter(node -> node.id().equals(useCaseId) && node.kind() == BehaviorNodeKind.USE_CASE)
                .findFirst().orElse(null);
        if (selected == null) return Neighborhood.empty();
        Set<String> nodeIds = new LinkedHashSet<>();
        Set<String> edgeIds = new LinkedHashSet<>();
        nodeIds.add(selected.id());
        for (BehaviorEdge edge : document.edges()) {
            if (edge.sourceNodeId().equals(selected.id()) || edge.targetNodeId().equals(selected.id())) {
                edgeIds.add(edge.id());
                nodeIds.add(edge.sourceNodeId());
                nodeIds.add(edge.targetNodeId());
            }
        }
        return new Neighborhood(nodeIds, edgeIds);
    }

    public record Neighborhood(Set<String> nodeIds, Set<String> edgeIds) {
        public Neighborhood {
            nodeIds = Set.copyOf(nodeIds == null ? Set.of() : nodeIds);
            edgeIds = Set.copyOf(edgeIds == null ? Set.of() : edgeIds);
        }
        public static Neighborhood empty() { return new Neighborhood(Set.of(), Set.of()); }
        public boolean available() { return !nodeIds.isEmpty(); }
    }
}
