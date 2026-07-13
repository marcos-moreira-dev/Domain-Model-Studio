package com.marcosmoreira.domainmodelstudio.presentation.logicalbusinessgraph;

import com.marcosmoreira.domainmodelstudio.application.logicalbusiness.LogicalBusinessGraphNeighborhoodQuery;
import com.marcosmoreira.domainmodelstudio.domain.logicalbusinessgraph.LogicalBusinessGraphDocument;
import com.marcosmoreira.domainmodelstudio.presentation.interactivecanvas.CanvasNodeEmphasis;

/** Estado efímero del foco de vecindad directa del grafo lógico. */
final class LogicalBusinessGraphCanvasFocusState {
    private LogicalBusinessGraphNeighborhoodQuery.Neighborhood neighborhood =
            LogicalBusinessGraphNeighborhoodQuery.Neighborhood.empty();

    void update(boolean enabled, LogicalBusinessGraphDocument document, String selectedCode) {
        neighborhood = enabled
                ? new LogicalBusinessGraphNeighborhoodQuery().find(document, selectedCode)
                : LogicalBusinessGraphNeighborhoodQuery.Neighborhood.empty();
    }
    double nodeOpacity(String code) { return neighborhood.available() && !neighborhood.nodeCodes().contains(normalize(code)) ? 0.20 : 1.0; }
    double edgeOpacity(String id) { return neighborhood.available() && !neighborhood.edgeIds().contains(id) ? 0.12 : 1.0; }
    CanvasNodeEmphasis emphasis(String code) {
        String normalized = normalize(code);
        if (!neighborhood.available()) return CanvasNodeEmphasis.NONE;
        if (neighborhood.focusCode().equals(normalized)) return CanvasNodeEmphasis.PRIMARY;
        return neighborhood.adjacent(normalized) ? CanvasNodeEmphasis.ADJACENT : CanvasNodeEmphasis.NONE;
    }
    String fingerprint() { return neighborhood.focusCode() + '|' + neighborhood.nodeCodes() + '|' + neighborhood.edgeIds(); }
    private static String normalize(String value) { return value == null ? "" : value.strip().toUpperCase(); }
}
