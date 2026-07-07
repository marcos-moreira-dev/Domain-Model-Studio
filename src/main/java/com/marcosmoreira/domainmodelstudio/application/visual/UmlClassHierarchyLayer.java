package com.marcosmoreira.domainmodelstudio.application.visual;

import java.util.List;

/** Capa estable de la jerarquía UML después de condensar ciclos. */
public record UmlClassHierarchyLayer(
        int level,
        List<String> componentIds,
        List<String> classIds
) {
    public UmlClassHierarchyLayer {
        level = Math.max(0, level);
        componentIds = List.copyOf(componentIds == null ? List.of() : componentIds);
        classIds = List.copyOf(classIds == null ? List.of() : classIds);
    }
}
