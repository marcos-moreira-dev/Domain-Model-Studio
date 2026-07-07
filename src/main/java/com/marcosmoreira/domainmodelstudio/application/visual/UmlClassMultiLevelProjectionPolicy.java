package com.marcosmoreira.domainmodelstudio.application.visual;

import com.marcosmoreira.domainmodelstudio.domain.umlclass.UmlClassNode;
import com.marcosmoreira.domainmodelstudio.domain.umlclass.UmlClassRelation;
import com.marcosmoreira.domainmodelstudio.domain.umlclass.UmlModuleGroup;
import com.marcosmoreira.domainmodelstudio.domain.umlclass.UmlRelationKind;
import java.util.ArrayList;
import java.util.Comparator;
import java.util.LinkedHashMap;
import java.util.LinkedHashSet;
import java.util.List;
import java.util.Map;
import java.util.Set;

/**
 * Proyecta un UML completo a niveles módulo/clase sin mutar su semántica.
 *
 * <p>Las relaciones que atraviesan un módulo contraído se redirigen al módulo y
 * se agregan de forma determinista por extremos y tipo. Las relaciones internas
 * del mismo módulo contraído desaparecen solo de la vista.</p>
 */
public final class UmlClassMultiLevelProjectionPolicy {

    private final UmlClassRelationNoiseReductionPolicy relationNoisePolicy =
            new UmlClassRelationNoiseReductionPolicy();

    public UmlClassMultiLevelProjection project(
            List<UmlModuleGroup> modules,
            List<UmlClassNode> classes,
            List<UmlClassRelation> relations,
            Set<String> manuallyCollapsedModuleIds,
            UmlClassSemanticZoomLevel level
    ) {
        return project(modules, classes, relations, manuallyCollapsedModuleIds, Set.of(), level);
    }

    /**
     * Proyecta respetando expansiones manuales que tienen precedencia sobre el
     * auto-colapso del nivel overview, pero no sobre un colapso manual explícito.
     */
    public UmlClassMultiLevelProjection project(
            List<UmlModuleGroup> modules,
            List<UmlClassNode> classes,
            List<UmlClassRelation> relations,
            Set<String> manuallyCollapsedModuleIds,
            Set<String> manuallyExpandedModuleIds,
            UmlClassSemanticZoomLevel level
    ) {
        List<UmlModuleGroup> safeModules = List.copyOf(modules == null ? List.of() : modules);
        List<UmlClassNode> safeClasses = List.copyOf(classes == null ? List.of() : classes);
        List<UmlClassRelation> safeRelations = List.copyOf(relations == null ? List.of() : relations);
        UmlClassSemanticZoomLevel safeLevel = level == null ? UmlClassSemanticZoomLevel.DETAIL : level;

        Set<String> visibleModuleIds = safeModules.stream()
                .map(UmlModuleGroup::id)
                .collect(java.util.stream.Collectors.toCollection(LinkedHashSet::new));
        LinkedHashSet<String> effectiveCollapsed = new LinkedHashSet<>();
        LinkedHashSet<String> manualCollapsed = new LinkedHashSet<>();
        if (manuallyCollapsedModuleIds != null) {
            manuallyCollapsedModuleIds.stream().filter(visibleModuleIds::contains).sorted()
                    .forEach(manualCollapsed::add);
        }
        effectiveCollapsed.addAll(manualCollapsed);
        if (safeLevel.autoCollapsesModules()) {
            Set<String> expandedOverrides = manuallyExpandedModuleIds == null ? Set.of()
                    : manuallyExpandedModuleIds.stream().filter(visibleModuleIds::contains)
                            .collect(java.util.stream.Collectors.toSet());
            safeModules.stream().map(UmlModuleGroup::id).sorted()
                    .filter(id -> !expandedOverrides.contains(id))
                    .forEach(effectiveCollapsed::add);
        }

        Map<String, UmlClassNode> classById = safeClasses.stream().collect(java.util.stream.Collectors.toMap(
                UmlClassNode::id,
                node -> node,
                (left, right) -> left,
                LinkedHashMap::new));

        List<UmlClassNode> visibleClasses = safeClasses.stream()
                .filter(node -> !effectiveCollapsed.contains(node.moduleId()))
                .toList();

        Map<RelationKey, List<UmlClassRelation>> relationGroups = new LinkedHashMap<>();
        safeRelations.stream()
                .sorted(Comparator.comparing(UmlClassRelation::id))
                .forEach(relation -> {
                    UmlClassNode sourceClass = classById.get(relation.sourceClassId());
                    UmlClassNode targetClass = classById.get(relation.targetClassId());
                    if (sourceClass == null || targetClass == null) {
                        return;
                    }
                    var endpoints = relationNoisePolicy.endpointsFor(
                            sourceClass,
                            targetClass,
                            relation.kind(),
                            effectiveCollapsed,
                            visibleModuleIds,
                            safeLevel);
                    UmlClassProjectionEndpoint source = endpoints.source();
                    UmlClassProjectionEndpoint target = endpoints.target();
                    if (source.equals(target)) {
                        return;
                    }
                    RelationKey key = new RelationKey(source, target, relation.kind());
                    relationGroups.computeIfAbsent(key, ignored -> new ArrayList<>()).add(relation);
                });

        List<UmlClassProjectedRelation> projectedRelations = relationGroups.entrySet().stream()
                .sorted(Comparator
                        .comparingInt((Map.Entry<RelationKey, List<UmlClassRelation>> entry) ->
                                relationNoisePolicy.priority(entry.getKey().kind()))
                        .thenComparing(Map.Entry::getKey))
                .map(entry -> projectedRelation(entry.getKey(), entry.getValue()))
                .toList();

        return new UmlClassMultiLevelProjection(
                safeLevel,
                safeModules,
                visibleClasses,
                projectedRelations,
                effectiveCollapsed);
    }

    private static UmlClassProjectedRelation projectedRelation(RelationKey key, List<UmlClassRelation> sourceRelations) {
        List<String> sourceIds = sourceRelations.stream().map(UmlClassRelation::id).sorted().toList();
        boolean originalShape = sourceIds.size() == 1
                && key.source.kind() == UmlClassProjectionEndpointKind.CLASS
                && key.target.kind() == UmlClassProjectionEndpointKind.CLASS;
        String id = originalShape ? sourceIds.get(0) : projectedId(key);
        String label = sourceIds.size() == 1
                ? firstNonBlank(sourceRelations.get(0).label(), key.kind.displayName())
                : key.kind.displayName() + " · " + sourceIds.size();
        return new UmlClassProjectedRelation(id, key.source, key.target, key.kind, label, sourceIds);
    }

    private static String projectedId(RelationKey key) {
        return "t056|" + key.source.stableToken() + "->" + key.target.stableToken() + "|" + key.kind.name().toLowerCase();
    }

    private static String firstNonBlank(String... values) {
        for (String value : values) {
            String normalized = value == null ? "" : value.strip();
            if (!normalized.isBlank()) {
                return normalized;
            }
        }
        return "";
    }

    private record RelationKey(
            UmlClassProjectionEndpoint source,
            UmlClassProjectionEndpoint target,
            UmlRelationKind kind
    ) implements Comparable<RelationKey> {
        @Override
        public int compareTo(RelationKey other) {
            int sourceOrder = source.stableToken().compareTo(other.source.stableToken());
            if (sourceOrder != 0) {
                return sourceOrder;
            }
            int targetOrder = target.stableToken().compareTo(other.target.stableToken());
            if (targetOrder != 0) {
                return targetOrder;
            }
            return kind.name().compareTo(other.kind.name());
        }
    }
}
