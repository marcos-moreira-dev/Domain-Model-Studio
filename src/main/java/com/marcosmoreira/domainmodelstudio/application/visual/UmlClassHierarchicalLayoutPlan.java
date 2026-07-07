package com.marcosmoreira.domainmodelstudio.application.visual;

import java.util.List;
import java.util.Map;

/** Plan jerárquico reproducible: niveles DAG, orden intra-capa y métrica de cruces. */
public record UmlClassHierarchicalLayoutPlan(
        List<UmlClassHierarchyLayer> layers,
        Map<String, Integer> levelByComponentId,
        Map<String, Integer> levelByClassId,
        Map<String, Integer> slotByClassId,
        List<String> topologicalComponentOrder,
        List<String> orderedClassIds,
        long crossingsBeforeMinimization,
        long crossingsAfterMinimization
) {
    public UmlClassHierarchicalLayoutPlan {
        layers = List.copyOf(layers == null ? List.of() : layers);
        levelByComponentId = Map.copyOf(levelByComponentId == null ? Map.of() : levelByComponentId);
        levelByClassId = Map.copyOf(levelByClassId == null ? Map.of() : levelByClassId);
        slotByClassId = Map.copyOf(slotByClassId == null ? Map.of() : slotByClassId);
        topologicalComponentOrder = List.copyOf(
                topologicalComponentOrder == null ? List.of() : topologicalComponentOrder);
        orderedClassIds = List.copyOf(orderedClassIds == null ? List.of() : orderedClassIds);
        crossingsBeforeMinimization = Math.max(0L, crossingsBeforeMinimization);
        crossingsAfterMinimization = Math.max(0L, crossingsAfterMinimization);
    }

    public boolean improvedCrossings() {
        return crossingsAfterMinimization < crossingsBeforeMinimization;
    }
}
