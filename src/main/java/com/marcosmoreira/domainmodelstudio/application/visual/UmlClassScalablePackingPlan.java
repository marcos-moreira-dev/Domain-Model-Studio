package com.marcosmoreira.domainmodelstudio.application.visual;

import java.util.List;
import java.util.Map;

/** Resultado auditable del packing de componentes desconectados de un módulo UML. */
public record UmlClassScalablePackingPlan(
        Map<String, UmlClassPackedPlacement> placementByClassId,
        List<UmlClassPackedComponent> components,
        double width,
        double height,
        int classCount,
        int relationCount
) {
    public UmlClassScalablePackingPlan {
        placementByClassId = Map.copyOf(placementByClassId == null ? Map.of() : placementByClassId);
        components = List.copyOf(components == null ? List.of() : components);
        width = Math.max(0.0, width);
        height = Math.max(0.0, height);
        classCount = Math.max(0, classCount);
        relationCount = Math.max(0, relationCount);
    }

    public static UmlClassScalablePackingPlan empty() {
        return new UmlClassScalablePackingPlan(Map.of(), List.of(), 0.0, 0.0, 0, 0);
    }
}
