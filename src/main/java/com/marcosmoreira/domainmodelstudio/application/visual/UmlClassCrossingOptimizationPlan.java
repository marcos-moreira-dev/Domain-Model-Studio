package com.marcosmoreira.domainmodelstudio.application.visual;

import java.util.ArrayList;
import java.util.List;

/** Resultado medible de la optimización global de orden dentro de capas UML. */
public record UmlClassCrossingOptimizationPlan(
        List<List<String>> layers,
        long crossingsBefore,
        long crossingsAfter,
        long weightedCostBefore,
        long weightedCostAfter
) {
    public UmlClassCrossingOptimizationPlan {
        ArrayList<List<String>> copy = new ArrayList<>();
        for (List<String> layer : layers == null ? List.<List<String>>of() : layers) {
            copy.add(List.copyOf(layer == null ? List.of() : layer));
        }
        layers = List.copyOf(copy);
        crossingsBefore = Math.max(0L, crossingsBefore);
        crossingsAfter = Math.max(0L, crossingsAfter);
        weightedCostBefore = Math.max(0L, weightedCostBefore);
        weightedCostAfter = Math.max(0L, weightedCostAfter);
    }
}
