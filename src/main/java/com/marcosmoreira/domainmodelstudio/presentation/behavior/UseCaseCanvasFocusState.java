package com.marcosmoreira.domainmodelstudio.presentation.behavior;

import com.marcosmoreira.domainmodelstudio.application.behavior.UseCaseNeighborhoodQuery;
import com.marcosmoreira.domainmodelstudio.domain.behavior.BehaviorDiagramDocument;

/** Estado efímero del foco de vecindad; nunca se serializa en el proyecto. */
final class UseCaseCanvasFocusState {
    private UseCaseNeighborhoodQuery.Neighborhood neighborhood = UseCaseNeighborhoodQuery.Neighborhood.empty();

    void update(boolean enabled, BehaviorDiagramDocument document, String selectedNodeId) {
        neighborhood = enabled
                ? new UseCaseNeighborhoodQuery().find(document, selectedNodeId)
                : UseCaseNeighborhoodQuery.Neighborhood.empty();
    }

    double nodeOpacity(String rawId) {
        return neighborhood.available() && !neighborhood.nodeIds().contains(rawId) ? 0.22 : 1.0;
    }

    double edgeOpacity(String rawId) {
        return neighborhood.available() && !neighborhood.edgeIds().contains(rawId) ? 0.14 : 1.0;
    }

    String fingerprint() { return neighborhood.nodeIds() + "|" + neighborhood.edgeIds(); }
}
