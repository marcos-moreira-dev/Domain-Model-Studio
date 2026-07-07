package com.marcosmoreira.domainmodelstudio.application.visual;

/** Coordenada local de una clase dentro del packing escalable de su módulo. */
public record UmlClassPackedPlacement(
        double x,
        double y,
        String componentId,
        int componentIndex,
        int hierarchyLevel,
        int hierarchySlot
) {
    public UmlClassPackedPlacement {
        if (!Double.isFinite(x) || !Double.isFinite(y) || x < 0.0 || y < 0.0) {
            throw new IllegalArgumentException("Las coordenadas packed deben ser finitas y no negativas.");
        }
        componentId = componentId == null ? "" : componentId;
        componentIndex = Math.max(0, componentIndex);
        hierarchyLevel = Math.max(0, hierarchyLevel);
        hierarchySlot = Math.max(0, hierarchySlot);
    }
}
