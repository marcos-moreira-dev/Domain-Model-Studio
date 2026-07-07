package com.marcosmoreira.domainmodelstudio.application.visual;

import com.marcosmoreira.domainmodelstudio.domain.umlclass.UmlClassNode;
import com.marcosmoreira.domainmodelstudio.domain.umlclass.UmlRelationKind;
import java.util.Set;

/**
 * Decide cuándo una relación UML puede resumirse visualmente sin mezclar semánticas.
 *
 * <p>Herencia y realización conservan extremos de clase siempre que esas clases estén
 * materializadas. En overview, asociaciones y dependencias entre módulos distintos
 * pueden resumirse por módulo. Structure/detail vuelven a expandirlas.</p>
 */
public final class UmlClassRelationNoiseReductionPolicy {

    public ProjectedEndpoints endpointsFor(
            UmlClassNode source,
            UmlClassNode target,
            UmlRelationKind kind,
            Set<String> collapsedModuleIds,
            Set<String> visibleModuleIds,
            UmlClassSemanticZoomLevel level
    ) {
        UmlClassSemanticZoomLevel safeLevel = level == null ? UmlClassSemanticZoomLevel.DETAIL : level;
        UmlRelationKind safeKind = kind == null ? UmlRelationKind.ASSOCIATION : kind;
        Set<String> collapsed = collapsedModuleIds == null ? Set.of() : collapsedModuleIds;
        Set<String> visibleModules = visibleModuleIds == null ? Set.of() : visibleModuleIds;

        UmlClassProjectionEndpoint sourceEndpoint = endpointFor(source, collapsed);
        UmlClassProjectionEndpoint targetEndpoint = endpointFor(target, collapsed);
        if (safeLevel == UmlClassSemanticZoomLevel.OVERVIEW
                && overviewSummarizable(safeKind)
                && crossModule(source, target, visibleModules)
                && sameMaterializationGranularity(sourceEndpoint, targetEndpoint)) {
            return new ProjectedEndpoints(
                    UmlClassProjectionEndpoint.module(source.moduleId()),
                    UmlClassProjectionEndpoint.module(target.moduleId()));
        }
        return new ProjectedEndpoints(sourceEndpoint, targetEndpoint);
    }

    public boolean overviewSummarizable(UmlRelationKind kind) {
        return kind == UmlRelationKind.ASSOCIATION || kind == UmlRelationKind.DEPENDENCY;
    }

    public int priority(UmlRelationKind kind) {
        if (kind == null) return 6;
        return switch (kind) {
            case INHERITANCE -> 0;
            case IMPLEMENTATION -> 1;
            case COMPOSITION -> 2;
            case AGGREGATION -> 3;
            case ASSOCIATION -> 4;
            case DEPENDENCY -> 5;
        };
    }

    private static boolean sameMaterializationGranularity(
            UmlClassProjectionEndpoint source,
            UmlClassProjectionEndpoint target
    ) {
        return source.kind() == target.kind();
    }

    private static UmlClassProjectionEndpoint endpointFor(UmlClassNode node, Set<String> collapsedModules) {
        if (node != null && !node.moduleId().isBlank() && collapsedModules.contains(node.moduleId())) {
            return UmlClassProjectionEndpoint.module(node.moduleId());
        }
        return UmlClassProjectionEndpoint.umlClass(node.id());
    }

    private static boolean crossModule(
            UmlClassNode source,
            UmlClassNode target,
            Set<String> visibleModuleIds
    ) {
        if (source == null || target == null) return false;
        String sourceModule = source.moduleId();
        String targetModule = target.moduleId();
        return !sourceModule.isBlank()
                && !targetModule.isBlank()
                && !sourceModule.equals(targetModule)
                && visibleModuleIds.contains(sourceModule)
                && visibleModuleIds.contains(targetModule);
    }

    public record ProjectedEndpoints(
            UmlClassProjectionEndpoint source,
            UmlClassProjectionEndpoint target
    ) {
        public ProjectedEndpoints {
            if (source == null || target == null) {
                throw new IllegalArgumentException("Los extremos proyectados UML no pueden ser null");
            }
        }
    }
}
