package com.marcosmoreira.domainmodelstudio.application.visual;

import com.marcosmoreira.domainmodelstudio.domain.umlclass.UmlClassNode;
import com.marcosmoreira.domainmodelstudio.domain.umlclass.UmlClassRelation;
import java.util.ArrayList;
import java.util.Comparator;
import java.util.HashMap;
import java.util.HashSet;
import java.util.LinkedHashMap;
import java.util.LinkedHashSet;
import java.util.List;
import java.util.Locale;
import java.util.Map;
import java.util.Set;

/**
 * Materializa capas locales leyendo primero la semántica UML y después las familias técnicas.
 * Las relaciones débiles nunca desplazan una jerarquía o composición ya identificada.
 */
final class UmlClassProfessionalLocalLayoutPolicy {

    private final UmlClassSemanticRoleClassifier roleClassifier = new UmlClassSemanticRoleClassifier();
    private final UmlClassProfessionalRelationPolicy relationPolicy = new UmlClassProfessionalRelationPolicy();
    private final UmlClassHierarchicalLayoutPolicy hierarchicalPolicy = new UmlClassHierarchicalLayoutPolicy();
    private final UmlClassGlobalCrossingMinimizationPolicy crossingMinimizationPolicy =
            new UmlClassGlobalCrossingMinimizationPolicy();

    List<List<String>> layersFor(
            List<UmlClassNode> classes,
            List<UmlClassRelation> relations
    ) {
        List<UmlClassNode> safeClasses = classes == null ? List.of() : classes;
        List<UmlClassRelation> safeRelations = relations == null ? List.of() : relations;
        if (safeClasses.isEmpty()) return List.of();

        UmlClassBackboneSelection selection = relationPolicy.backboneSelection(safeRelations);
        if (selection.tier() == UmlClassStructuralRelationTier.NONE) {
            return crossingMinimizationPolicy
                    .optimize(semanticLayers(safeClasses, safeRelations), safeRelations)
                    .layers();
        }

        UmlClassHierarchicalLayoutPlan hierarchy = hierarchicalPolicy.plan(safeClasses, selection.relations());
        Set<String> participants = relationParticipants(selection.relations());
        Map<String, UmlClassNode> byId = byId(safeClasses);
        Map<String, Integer> baseSlots = hierarchy.slotByClassId();
        Map<String, Integer> weightedDegree = weightedDegree(safeClasses, safeRelations);
        ArrayList<List<String>> result = new ArrayList<>();
        LinkedHashSet<String> placed = new LinkedHashSet<>();

        for (UmlClassHierarchyLayer layer : hierarchy.layers()) {
            List<String> ids = layer.classIds().stream()
                    .filter(participants::contains)
                    .filter(byId::containsKey)
                    .sorted(layerComparator(selection.tier(), byId, baseSlots, weightedDegree))
                    .toList();
            if (!ids.isEmpty()) {
                result.add(ids);
                placed.addAll(ids);
            }
        }

        List<UmlClassNode> remaining = safeClasses.stream()
                .filter(node -> !placed.contains(node.id()))
                .toList();
        if (selection.tier() == UmlClassStructuralRelationTier.HIERARCHY && !result.isEmpty()) {
            List<String> unknownSideLane = remaining.stream()
                    .filter(node -> roleClassifier.classify(node) == UmlClassSemanticRole.UNKNOWN)
                    .sorted(Comparator.comparing(node -> normalize(node.displayName())))
                    .map(UmlClassNode::id)
                    .toList();
            if (!unknownSideLane.isEmpty()) {
                ArrayList<String> firstLayer = new ArrayList<>(result.get(0));
                firstLayer.addAll(unknownSideLane);
                result.set(0, List.copyOf(firstLayer));
                placed.addAll(unknownSideLane);
                remaining = remaining.stream().filter(node -> !placed.contains(node.id())).toList();
            }
        }
        result.addAll(semanticLayers(remaining, safeRelations));

        // Defensa determinista: ninguna clase puede perderse por metadata o relaciones parciales.
        List<String> missing = safeClasses.stream()
                .map(UmlClassNode::id)
                .filter(id -> result.stream().noneMatch(layer -> layer.contains(id)))
                .sorted()
                .toList();
        if (!missing.isEmpty()) result.add(missing);
        return crossingMinimizationPolicy.optimize(List.copyOf(result), safeRelations).layers();
    }

    private List<List<String>> semanticLayers(
            List<UmlClassNode> classes,
            List<UmlClassRelation> relations
    ) {
        if (classes == null || classes.isEmpty()) return List.of();
        Map<String, Integer> degree = weightedDegree(classes, relations);
        Map<Integer, List<UmlClassNode>> byBand = new LinkedHashMap<>();
        classes.stream()
                .sorted(Comparator.comparingInt((UmlClassNode node) -> semanticBand(roleClassifier.classify(node)))
                        .thenComparing(node -> normalize(node.displayName()))
                        .thenComparing(UmlClassNode::id))
                .forEach(node -> byBand
                        .computeIfAbsent(semanticBand(roleClassifier.classify(node)), ignored -> new ArrayList<>())
                        .add(node));

        ArrayList<List<String>> result = new ArrayList<>();
        byBand.entrySet().stream()
                .sorted(Map.Entry.comparingByKey())
                .forEach(entry -> result.add(entry.getValue().stream()
                        .sorted(Comparator
                                .comparingInt((UmlClassNode node) -> roleClassifier.classify(node).layoutRank())
                                .thenComparing((UmlClassNode node) -> -degree.getOrDefault(node.id(), 0))
                                .thenComparing(node -> normalize(node.displayName()))
                                .thenComparing(UmlClassNode::id))
                        .map(UmlClassNode::id)
                        .toList()));
        return List.copyOf(result);
    }

    private Comparator<String> layerComparator(
            UmlClassStructuralRelationTier tier,
            Map<String, UmlClassNode> byId,
            Map<String, Integer> baseSlots,
            Map<String, Integer> weightedDegree
    ) {
        Comparator<String> stable = Comparator
                .comparingInt((String id) -> roleClassifier.classify(byId.get(id)).layoutRank())
                .thenComparing((String id) -> -weightedDegree.getOrDefault(id, 0))
                .thenComparing(id -> normalize(byId.get(id).displayName()))
                .thenComparing(id -> id);
        if (tier == UmlClassStructuralRelationTier.HIERARCHY) {
            // La forma del árbol de generalización prevalece sobre cualquier familia técnica.
            return Comparator
                    .comparingInt((String id) -> baseSlots.getOrDefault(id, Integer.MAX_VALUE))
                    .thenComparing(stable);
        }
        return stable.thenComparingInt(id -> baseSlots.getOrDefault(id, Integer.MAX_VALUE));
    }

    private static Set<String> relationParticipants(List<UmlClassRelation> relations) {
        HashSet<String> result = new HashSet<>();
        for (UmlClassRelation relation : relations == null ? List.<UmlClassRelation>of() : relations) {
            if (relation == null) continue;
            result.add(relation.sourceClassId());
            result.add(relation.targetClassId());
        }
        return Set.copyOf(result);
    }

    private static Map<String, Integer> weightedDegree(
            List<UmlClassNode> classes,
            List<UmlClassRelation> relations
    ) {
        Set<String> ids = new HashSet<>();
        for (UmlClassNode node : classes == null ? List.<UmlClassNode>of() : classes) ids.add(node.id());
        HashMap<String, Integer> result = new HashMap<>();
        for (UmlClassRelation relation : relations == null ? List.<UmlClassRelation>of() : relations) {
            if (relation == null) continue;
            int weight = switch (relation.kind()) {
                case INHERITANCE, IMPLEMENTATION -> 8;
                case COMPOSITION, AGGREGATION -> 6;
                case ASSOCIATION -> 3;
                case DEPENDENCY -> 1;
            };
            if (ids.contains(relation.sourceClassId())) result.merge(relation.sourceClassId(), weight, Integer::sum);
            if (ids.contains(relation.targetClassId())) result.merge(relation.targetClassId(), weight, Integer::sum);
        }
        return Map.copyOf(result);
    }

    private static Map<String, UmlClassNode> byId(List<UmlClassNode> classes) {
        LinkedHashMap<String, UmlClassNode> result = new LinkedHashMap<>();
        for (UmlClassNode node : classes) result.put(node.id(), node);
        return Map.copyOf(result);
    }

    private static int semanticBand(UmlClassSemanticRole role) {
        return switch (role) {
            case CONTRACT, BASE -> 0;
            case CONTROLLER -> 1;
            case APPLICATION, SERVICE, COMPONENT -> 2;
            case DTO, MAPPER, UNKNOWN, DOMAIN -> 3;
            case REPOSITORY -> 4;
            case INFRASTRUCTURE -> 5;
        };
    }

    private static String normalize(String value) {
        return value == null ? "" : value.strip().toLowerCase(Locale.ROOT);
    }
}
