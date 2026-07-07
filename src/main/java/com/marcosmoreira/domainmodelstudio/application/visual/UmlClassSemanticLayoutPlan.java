package com.marcosmoreira.domainmodelstudio.application.visual;

import java.util.List;
import java.util.Map;

/** Resultado auditable del prototipo de layout semántico de UML Clases. */
public record UmlClassSemanticLayoutPlan(
        List<String> rootClassIds,
        List<String> traversalOrder,
        Map<String, Integer> semanticDepthByClassId
) {
    public UmlClassSemanticLayoutPlan {
        rootClassIds = List.copyOf(rootClassIds == null ? List.of() : rootClassIds);
        traversalOrder = List.copyOf(traversalOrder == null ? List.of() : traversalOrder);
        semanticDepthByClassId = Map.copyOf(semanticDepthByClassId == null ? Map.of() : semanticDepthByClassId);
    }
}
