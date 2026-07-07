package com.marcosmoreira.domainmodelstudio.application.visual;

import com.marcosmoreira.domainmodelstudio.domain.umlclass.UmlClassNode;
import com.marcosmoreira.domainmodelstudio.domain.umlclass.UmlModuleGroup;
import java.util.List;
import java.util.Set;

/** Resultado inmutable de una vista multinivel UML Clases. */
public record UmlClassMultiLevelProjection(
        UmlClassSemanticZoomLevel level,
        List<UmlModuleGroup> modules,
        List<UmlClassNode> classes,
        List<UmlClassProjectedRelation> relations,
        Set<String> effectiveCollapsedModuleIds
) {
    public UmlClassMultiLevelProjection {
        level = level == null ? UmlClassSemanticZoomLevel.DETAIL : level;
        modules = List.copyOf(modules == null ? List.of() : modules);
        classes = List.copyOf(classes == null ? List.of() : classes);
        relations = List.copyOf(relations == null ? List.of() : relations);
        effectiveCollapsedModuleIds = Set.copyOf(effectiveCollapsedModuleIds == null ? Set.of() : effectiveCollapsedModuleIds);
    }

    public static UmlClassMultiLevelProjection empty(UmlClassSemanticZoomLevel level) {
        return new UmlClassMultiLevelProjection(level, List.of(), List.of(), List.of(), Set.of());
    }

    /** Cantidad de relaciones fuente representadas por conectores resumidos o redirigidos. */
    public int summarizedRelationCount() {
        return relations.stream()
                .filter(relation -> !relation.usesOriginalConnectorLayout())
                .mapToInt(relation -> relation.sourceRelationIds().size())
                .sum();
    }

    /** Cantidad total de relaciones originales representadas por la proyección visible. */
    public int sourceRelationCount() {
        return relations.stream().mapToInt(relation -> relation.sourceRelationIds().size()).sum();
    }

    public int aggregatedConnectorCount() {
        return (int) relations.stream().filter(UmlClassProjectedRelation::aggregated).count();
    }
}
