package com.marcosmoreira.domainmodelstudio.application.visual;

import com.marcosmoreira.domainmodelstudio.domain.umlclass.UmlClassDiagramDocument;
import com.marcosmoreira.domainmodelstudio.domain.umlclass.UmlClassNode;
import com.marcosmoreira.domainmodelstudio.domain.umlclass.UmlClassRelation;
import java.util.ArrayList;
import java.util.Comparator;
import java.util.HashMap;
import java.util.LinkedHashMap;
import java.util.List;
import java.util.Map;
import java.util.Objects;
import java.util.OptionalDouble;

/**
 * Construye capas jerárquicas sobre el DAG condensado y reduce cruces con barridos
 * barycenter deterministas. Los ciclos permanecen como una única componente visual.
 */
public final class UmlClassHierarchicalLayoutPolicy {
    private static final int SWEEP_ROUNDS = 6;

    private final UmlClassStronglyConnectedComponentsPolicy sccPolicy =
            new UmlClassStronglyConnectedComponentsPolicy();
    private final UmlClassCondensationDagPolicy condensationPolicy = new UmlClassCondensationDagPolicy();
    private final UmlClassSemanticTraversalPolicy semanticTraversal = new UmlClassSemanticTraversalPolicy();

    public UmlClassHierarchicalLayoutPlan plan(UmlClassDiagramDocument document) {
        Objects.requireNonNull(document, "document");
        return plan(document.classes(), document.relations());
    }

    UmlClassHierarchicalLayoutPlan plan(List<UmlClassNode> classes, List<UmlClassRelation> relations) {
        List<UmlClassNode> safeClasses = classes == null ? List.of() : classes;
        List<UmlClassRelation> safeRelations = relations == null ? List.of() : relations;
        if (safeClasses.isEmpty()) return emptyPlan();

        UmlClassSemanticDirectedGraph graph = UmlClassSemanticDirectedGraph.from(safeClasses, safeRelations);
        UmlClassSemanticCondensationPlan condensation = condensationPolicy.condense(graph, sccPolicy.analyze(graph));
        Map<String, UmlClassSemanticComponent> componentById = componentMap(condensation.components());
        Map<String, Integer> semanticRank = semanticComponentRanks(safeClasses, safeRelations,
                condensation.componentIdByClassId());
        Map<String, Integer> topoRank = indexMap(condensation.topologicalComponentOrder());
        Comparator<String> stableOrder = Comparator
                .comparingInt((String id) -> semanticRank.getOrDefault(id, Integer.MAX_VALUE))
                .thenComparingInt(id -> topoRank.getOrDefault(id, Integer.MAX_VALUE))
                .thenComparing(id -> id);

        Map<String, Integer> levels = assignLongestPathLevels(condensation);
        List<List<String>> initialLayers = initialLayers(condensation, levels, stableOrder);
        long crossingsBefore = crossingCount(initialLayers, condensation.edges(), levels);
        List<List<String>> optimized = minimizeCrossings(initialLayers, condensation.edges(), levels, stableOrder);
        long crossingsAfter = crossingCount(optimized, condensation.edges(), levels);
        if (crossingsAfter > crossingsBefore) {
            optimized = deepCopy(initialLayers);
            crossingsAfter = crossingsBefore;
        }

        return materialize(condensation, componentById, levels, optimized, crossingsBefore, crossingsAfter);
    }

    private static UmlClassHierarchicalLayoutPlan materialize(
            UmlClassSemanticCondensationPlan condensation,
            Map<String, UmlClassSemanticComponent> componentById,
            Map<String, Integer> levels,
            List<List<String>> layers,
            long crossingsBefore,
            long crossingsAfter
    ) {
        ArrayList<UmlClassHierarchyLayer> layerRecords = new ArrayList<>();
        LinkedHashMap<String, Integer> levelByClass = new LinkedHashMap<>();
        LinkedHashMap<String, Integer> slotByClass = new LinkedHashMap<>();
        ArrayList<String> orderedClasses = new ArrayList<>();
        for (int level = 0; level < layers.size(); level++) {
            List<String> componentIds = List.copyOf(layers.get(level));
            ArrayList<String> classIds = new ArrayList<>();
            int slot = 0;
            for (String componentId : componentIds) {
                UmlClassSemanticComponent component = componentById.get(componentId);
                if (component == null) continue;
                for (String classId : component.classIds()) {
                    classIds.add(classId);
                    orderedClasses.add(classId);
                    levelByClass.put(classId, level);
                    slotByClass.put(classId, slot++);
                }
            }
            layerRecords.add(new UmlClassHierarchyLayer(level, componentIds, classIds));
        }
        return new UmlClassHierarchicalLayoutPlan(
                layerRecords,
                levels,
                levelByClass,
                slotByClass,
                condensation.topologicalComponentOrder(),
                orderedClasses,
                crossingsBefore,
                crossingsAfter);
    }

    private List<List<String>> minimizeCrossings(
            List<List<String>> initialLayers,
            List<UmlClassSemanticComponentEdge> edges,
            Map<String, Integer> levels,
            Comparator<String> stableOrder
    ) {
        List<List<String>> working = deepCopy(initialLayers);
        List<List<String>> best = deepCopy(initialLayers);
        ReferenceIndex references = ReferenceIndex.from(edges);
        long bestCrossings = crossingCount(best, edges, levels);
        for (int round = 0; round < SWEEP_ROUNDS; round++) {
            for (int level = 1; level < working.size(); level++) {
                reorderLayer(working, level, references, levels, true, stableOrder);
            }
            long downward = crossingCount(working, edges, levels);
            if (downward < bestCrossings) {
                bestCrossings = downward;
                best = deepCopy(working);
            }
            for (int level = working.size() - 2; level >= 0; level--) {
                reorderLayer(working, level, references, levels, false, stableOrder);
            }
            long upward = crossingCount(working, edges, levels);
            if (upward < bestCrossings) {
                bestCrossings = upward;
                best = deepCopy(working);
            }
        }
        return best;
    }

    private static void reorderLayer(
            List<List<String>> layers,
            int level,
            ReferenceIndex references,
            Map<String, Integer> levels,
            boolean usePredecessors,
            Comparator<String> stableOrder
    ) {
        List<String> current = new ArrayList<>(layers.get(level));
        if (current.size() < 2) return;
        Map<String, Slot> slots = slotMap(layers);
        Map<String, Double> score = new HashMap<>();
        for (int index = 0; index < current.size(); index++) {
            String componentId = current.get(index);
            OptionalDouble barycenter = referenceBarycenter(
                    componentId, references, levels, slots, usePredecessors);
            score.put(componentId, barycenter.orElse(normalized(index, current.size())));
        }
        current.sort(Comparator
                .comparingDouble((String id) -> score.getOrDefault(id, Double.MAX_VALUE))
                .thenComparing(stableOrder));
        layers.set(level, current);
    }

    private static OptionalDouble referenceBarycenter(
            String componentId,
            ReferenceIndex references,
            Map<String, Integer> levels,
            Map<String, Slot> slots,
            boolean predecessors
    ) {
        double total = 0.0;
        int count = 0;
        int currentLevel = levels.getOrDefault(componentId, 0);
        List<String> referenceIds = predecessors
                ? references.predecessors(componentId)
                : references.successors(componentId);
        for (String referenceId : referenceIds) {
            int referenceLevel = levels.getOrDefault(referenceId, currentLevel);
            if (predecessors && referenceLevel >= currentLevel) continue;
            if (!predecessors && referenceLevel <= currentLevel) continue;
            Slot slot = slots.get(referenceId);
            if (slot != null) {
                total += normalized(slot.index(), slot.layerSize());
                count++;
            }
        }
        return count == 0 ? OptionalDouble.empty() : OptionalDouble.of(total / count);
    }

    private static long crossingCount(
            List<List<String>> layers,
            List<UmlClassSemanticComponentEdge> edges,
            Map<String, Integer> levels
    ) {
        Map<String, Slot> slots = slotMap(layers);
        Map<LayerPair, List<EdgeSlots>> byPair = new HashMap<>();
        for (UmlClassSemanticComponentEdge edge : edges) {
            int sourceLevel = levels.getOrDefault(edge.sourceComponentId(), 0);
            int targetLevel = levels.getOrDefault(edge.targetComponentId(), 0);
            if (sourceLevel >= targetLevel) continue;
            Slot source = slots.get(edge.sourceComponentId());
            Slot target = slots.get(edge.targetComponentId());
            if (source == null || target == null) continue;
            byPair.computeIfAbsent(new LayerPair(sourceLevel, targetLevel), ignored -> new ArrayList<>())
                    .add(new EdgeSlots(source.index(), target.index()));
        }
        long crossings = 0L;
        for (List<EdgeSlots> pairEdges : byPair.values()) {
            crossings += countCrossings(pairEdges);
        }
        return crossings;
    }

    private static long countCrossings(List<EdgeSlots> pairEdges) {
        if (pairEdges.size() < 2) return 0L;
        pairEdges.sort(Comparator.comparingInt(EdgeSlots::sourceSlot).thenComparingInt(EdgeSlots::targetSlot));
        int maxTarget = pairEdges.stream().mapToInt(EdgeSlots::targetSlot).max().orElse(0);
        FenwickTree targetsSeen = new FenwickTree(maxTarget + 2);
        long crossings = 0L;
        long previousEdges = 0L;
        int index = 0;
        while (index < pairEdges.size()) {
            int sourceSlot = pairEdges.get(index).sourceSlot();
            int end = index;
            while (end < pairEdges.size() && pairEdges.get(end).sourceSlot() == sourceSlot) end++;
            for (int cursor = index; cursor < end; cursor++) {
                int targetSlot = pairEdges.get(cursor).targetSlot();
                crossings += previousEdges - targetsSeen.prefixSum(targetSlot);
            }
            for (int cursor = index; cursor < end; cursor++) {
                targetsSeen.add(pairEdges.get(cursor).targetSlot(), 1L);
                previousEdges++;
            }
            index = end;
        }
        return crossings;
    }

    private static Map<String, Integer> assignLongestPathLevels(UmlClassSemanticCondensationPlan condensation) {
        LinkedHashMap<String, Integer> levels = new LinkedHashMap<>();
        condensation.topologicalComponentOrder().forEach(id -> levels.put(id, 0));
        Map<String, List<String>> outgoing = new HashMap<>();
        for (UmlClassSemanticComponentEdge edge : condensation.edges()) {
            outgoing.computeIfAbsent(edge.sourceComponentId(), ignored -> new ArrayList<>())
                    .add(edge.targetComponentId());
        }
        for (String source : condensation.topologicalComponentOrder()) {
            int sourceLevel = levels.getOrDefault(source, 0);
            for (String target : outgoing.getOrDefault(source, List.of())) {
                levels.merge(target, sourceLevel + 1, Math::max);
            }
        }
        return Map.copyOf(levels);
    }

    private static List<List<String>> initialLayers(
            UmlClassSemanticCondensationPlan condensation,
            Map<String, Integer> levels,
            Comparator<String> stableOrder
    ) {
        int maxLevel = levels.values().stream().mapToInt(Integer::intValue).max().orElse(0);
        ArrayList<List<String>> result = new ArrayList<>();
        for (int level = 0; level <= maxLevel; level++) result.add(new ArrayList<>());
        for (String componentId : condensation.topologicalComponentOrder()) {
            result.get(levels.getOrDefault(componentId, 0)).add(componentId);
        }
        result.forEach(layer -> layer.sort(stableOrder));
        return result;
    }

    private Map<String, Integer> semanticComponentRanks(
            List<UmlClassNode> classes,
            List<UmlClassRelation> relations,
            Map<String, String> componentByClass
    ) {
        List<UmlClassNode> ordered = semanticTraversal.traverse(classes, relations).orderedNodes();
        HashMap<String, Integer> ranks = new HashMap<>();
        for (int index = 0; index < ordered.size(); index++) {
            String componentId = componentByClass.get(ordered.get(index).id());
            if (componentId != null) ranks.merge(componentId, index, Math::min);
        }
        return ranks;
    }

    private static Map<String, UmlClassSemanticComponent> componentMap(List<UmlClassSemanticComponent> components) {
        LinkedHashMap<String, UmlClassSemanticComponent> result = new LinkedHashMap<>();
        for (UmlClassSemanticComponent component : components) result.put(component.id(), component);
        return result;
    }

    private static Map<String, Integer> indexMap(List<String> ids) {
        HashMap<String, Integer> result = new HashMap<>();
        for (int index = 0; index < ids.size(); index++) result.put(ids.get(index), index);
        return result;
    }

    private static Map<String, Slot> slotMap(List<List<String>> layers) {
        HashMap<String, Slot> result = new HashMap<>();
        for (int level = 0; level < layers.size(); level++) {
            List<String> layer = layers.get(level);
            for (int index = 0; index < layer.size(); index++) {
                result.put(layer.get(index), new Slot(level, index, layer.size()));
            }
        }
        return result;
    }

    private static List<List<String>> deepCopy(List<List<String>> layers) {
        ArrayList<List<String>> copy = new ArrayList<>();
        for (List<String> layer : layers) copy.add(new ArrayList<>(layer));
        return copy;
    }

    private static double normalized(int index, int size) {
        return size <= 1 ? 0.0 : index / (double) (size - 1);
    }

    private static UmlClassHierarchicalLayoutPlan emptyPlan() {
        return new UmlClassHierarchicalLayoutPlan(
                List.of(), Map.of(), Map.of(), Map.of(), List.of(), List.of(), 0L, 0L);
    }

    private record ReferenceIndex(
            Map<String, List<String>> predecessorsById,
            Map<String, List<String>> successorsById
    ) {
        private static ReferenceIndex from(List<UmlClassSemanticComponentEdge> edges) {
            Map<String, List<String>> predecessors = new HashMap<>();
            Map<String, List<String>> successors = new HashMap<>();
            for (UmlClassSemanticComponentEdge edge : edges) {
                predecessors.computeIfAbsent(edge.targetComponentId(), ignored -> new ArrayList<>())
                        .add(edge.sourceComponentId());
                successors.computeIfAbsent(edge.sourceComponentId(), ignored -> new ArrayList<>())
                        .add(edge.targetComponentId());
            }
            return new ReferenceIndex(copyLists(predecessors), copyLists(successors));
        }

        private List<String> predecessors(String componentId) {
            return predecessorsById.getOrDefault(componentId, List.of());
        }

        private List<String> successors(String componentId) {
            return successorsById.getOrDefault(componentId, List.of());
        }

        private static Map<String, List<String>> copyLists(Map<String, List<String>> source) {
            Map<String, List<String>> copy = new HashMap<>();
            source.forEach((key, value) -> copy.put(key, List.copyOf(value)));
            return Map.copyOf(copy);
        }
    }

    private static final class FenwickTree {
        private final long[] tree;

        private FenwickTree(int size) {
            this.tree = new long[Math.max(2, size + 1)];
        }

        private void add(int index, long delta) {
            for (int cursor = index + 1; cursor < tree.length; cursor += cursor & -cursor) {
                tree[cursor] += delta;
            }
        }

        private long prefixSum(int index) {
            long sum = 0L;
            for (int cursor = Math.min(tree.length - 1, index + 1); cursor > 0; cursor -= cursor & -cursor) {
                sum += tree[cursor];
            }
            return sum;
        }
    }

    private record Slot(int level, int index, int layerSize) {
    }

    private record LayerPair(int sourceLevel, int targetLevel) {
    }

    private record EdgeSlots(int sourceSlot, int targetSlot) {
    }
}
