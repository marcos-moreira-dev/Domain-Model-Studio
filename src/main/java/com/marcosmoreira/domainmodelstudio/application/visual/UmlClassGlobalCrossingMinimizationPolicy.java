package com.marcosmoreira.domainmodelstudio.application.visual;

import com.marcosmoreira.domainmodelstudio.domain.umlclass.UmlClassRelation;
import com.marcosmoreira.domainmodelstudio.domain.umlclass.UmlRelationKind;
import java.util.ArrayList;
import java.util.Comparator;
import java.util.HashMap;
import java.util.HashSet;
import java.util.LinkedHashMap;
import java.util.List;
import java.util.Map;
import java.util.OptionalDouble;
import java.util.Set;

/**
 * Optimiza globalmente el orden de nodos ya estratificados sin cambiar de capa.
 *
 * <p>La política trabaja después del layout semántico de la Tanda 070. Combina barridos
 * barycenter/median top-down y bottom-up con transposición local. La función objetivo
 * pondera más los cruces que involucran jerarquía, realización y relaciones estructurales
 * fuertes, manteniendo determinismo y conservando siempre el mejor estado observado.</p>
 */
public final class UmlClassGlobalCrossingMinimizationPolicy {

    private static final int SWEEP_ROUNDS = 8;

    public UmlClassCrossingOptimizationPlan optimize(
            List<List<String>> layers,
            List<UmlClassRelation> relations
    ) {
        VisualLayoutCancellation.check();
        List<List<String>> initial = normalizeLayers(layers);
        if (initial.isEmpty()) return new UmlClassCrossingOptimizationPlan(List.of(), 0, 0, 0, 0);

        List<WeightedEdge> edges = edgesFor(initial, relations);
        CrossingScore before = score(initial, edges);
        if (edges.size() < 2) {
            return new UmlClassCrossingOptimizationPlan(initial,
                    before.crossings(), before.crossings(), before.weightedCost(), before.weightedCost());
        }

        List<List<String>> working = deepCopy(initial);
        List<List<String>> best = deepCopy(initial);
        CrossingScore bestScore = before;
        ReferenceIndex references = ReferenceIndex.from(edges);
        Map<String, Integer> originalOrder = originalOrder(initial);

        for (int round = 0; round < SWEEP_ROUNDS; round++) {
            VisualLayoutCancellation.check();
            for (int level = 1; level < working.size(); level++) {
                VisualLayoutCancellation.check();
                reorderLayer(working, level, references, true, originalOrder, round);
                transposeLocally(working, level, edges);
            }
            CrossingScore downward = score(working, edges);
            if (downward.betterThan(bestScore)) {
                bestScore = downward;
                best = deepCopy(working);
            }

            for (int level = working.size() - 2; level >= 0; level--) {
                VisualLayoutCancellation.check();
                reorderLayer(working, level, references, false, originalOrder, round);
                transposeLocally(working, level, edges);
            }
            CrossingScore upward = score(working, edges);
            if (upward.betterThan(bestScore)) {
                bestScore = upward;
                best = deepCopy(working);
            }
        }

        if (!bestScore.betterThan(before)) {
            best = initial;
            bestScore = before;
        }
        return new UmlClassCrossingOptimizationPlan(
                best,
                before.crossings(),
                bestScore.crossings(),
                before.weightedCost(),
                bestScore.weightedCost());
    }

    private static void reorderLayer(
            List<List<String>> layers,
            int level,
            ReferenceIndex references,
            boolean downward,
            Map<String, Integer> originalOrder,
            int round
    ) {
        List<String> current = new ArrayList<>(layers.get(level));
        if (current.size() < 2) return;

        Map<String, Slot> slots = slotMap(layers);
        Map<String, Double> scoreById = new HashMap<>();
        for (int index = 0; index < current.size(); index++) {
            String id = current.get(index);
            List<WeightedNeighbor> neighbors = downward
                    ? references.predecessors(id)
                    : references.successors(id);
            OptionalDouble barycenter = weightedBarycenter(neighbors, slots, level, downward);
            OptionalDouble median = weightedMedian(neighbors, slots, level, downward);
            double fallback = normalized(index, current.size());
            double mixed = switch (round % 3) {
                case 0 -> barycenter.orElseGet(() -> median.orElse(fallback));
                case 1 -> median.orElseGet(() -> barycenter.orElse(fallback));
                default -> barycenter.isPresent() && median.isPresent()
                        ? (barycenter.getAsDouble() + median.getAsDouble()) / 2.0
                        : barycenter.orElseGet(() -> median.orElse(fallback));
            };
            scoreById.put(id, mixed);
        }

        current.sort(Comparator
                .comparingDouble((String id) -> scoreById.getOrDefault(id, Double.MAX_VALUE))
                .thenComparingInt(id -> originalOrder.getOrDefault(id, Integer.MAX_VALUE))
                .thenComparing(id -> id));
        layers.set(level, current);
    }

    private static OptionalDouble weightedBarycenter(
            List<WeightedNeighbor> neighbors,
            Map<String, Slot> slots,
            int level,
            boolean downward
    ) {
        double total = 0.0;
        double weightTotal = 0.0;
        for (WeightedNeighbor neighbor : neighbors) {
            Slot slot = slots.get(neighbor.id());
            if (slot == null) continue;
            if (downward && slot.level() >= level) continue;
            if (!downward && slot.level() <= level) continue;
            total += normalized(slot.index(), slot.layerSize()) * neighbor.weight();
            weightTotal += neighbor.weight();
        }
        return weightTotal <= 0.0 ? OptionalDouble.empty() : OptionalDouble.of(total / weightTotal);
    }

    private static OptionalDouble weightedMedian(
            List<WeightedNeighbor> neighbors,
            Map<String, Slot> slots,
            int level,
            boolean downward
    ) {
        List<WeightedPosition> positions = new ArrayList<>();
        double totalWeight = 0.0;
        for (WeightedNeighbor neighbor : neighbors) {
            Slot slot = slots.get(neighbor.id());
            if (slot == null) continue;
            if (downward && slot.level() >= level) continue;
            if (!downward && slot.level() <= level) continue;
            positions.add(new WeightedPosition(normalized(slot.index(), slot.layerSize()), neighbor.weight()));
            totalWeight += neighbor.weight();
        }
        if (positions.isEmpty()) return OptionalDouble.empty();
        positions.sort(Comparator.comparingDouble(WeightedPosition::position));
        double threshold = totalWeight / 2.0;
        double cumulative = 0.0;
        for (WeightedPosition position : positions) {
            cumulative += position.weight();
            if (cumulative >= threshold) return OptionalDouble.of(position.position());
        }
        return OptionalDouble.of(positions.get(positions.size() - 1).position());
    }

    private static void transposeLocally(
            List<List<String>> layers,
            int level,
            List<WeightedEdge> edges
    ) {
        List<String> layer = layers.get(level);
        if (layer.size() < 2) return;
        boolean improved;
        int passes = 0;
        do {
            improved = false;
            for (int index = 0; index < layer.size() - 1; index++) {
                VisualLayoutCancellation.check();
                CrossingScore before = score(layers, edges);
                swap(layer, index, index + 1);
                CrossingScore after = score(layers, edges);
                if (after.betterThan(before)) {
                    improved = true;
                } else {
                    swap(layer, index, index + 1);
                }
            }
            passes++;
        } while (improved && passes < Math.max(2, layer.size()));
    }

    private static CrossingScore score(List<List<String>> layers, List<WeightedEdge> edges) {
        VisualLayoutCancellation.check();
        Map<String, Slot> slots = slotMap(layers);
        Map<LayerPair, List<EdgeSlots>> byPair = new HashMap<>();
        for (WeightedEdge edge : edges) {
            Slot a = slots.get(edge.sourceId());
            Slot b = slots.get(edge.targetId());
            if (a == null || b == null || a.level() == b.level()) continue;
            Slot low = a.level() < b.level() ? a : b;
            Slot high = a.level() < b.level() ? b : a;
            byPair.computeIfAbsent(new LayerPair(low.level(), high.level()), ignored -> new ArrayList<>())
                    .add(new EdgeSlots(low.index(), high.index(), edge.weight()));
        }

        long crossings = 0L;
        long weightedCost = 0L;
        for (List<EdgeSlots> pairEdges : byPair.values()) {
            CrossingScore pairScore = inversionScore(pairEdges);
            crossings += pairScore.crossings();
            weightedCost += pairScore.weightedCost();
        }
        return new CrossingScore(crossings, weightedCost);
    }

    /** Cuenta cruces e inversiones ponderadas en O(E log V), sin comparar cada par de aristas. */
    private static CrossingScore inversionScore(List<EdgeSlots> pairEdges) {
        if (pairEdges == null || pairEdges.size() < 2) return new CrossingScore(0L, 0L);
        ArrayList<EdgeSlots> ordered = new ArrayList<>(pairEdges);
        ordered.sort(Comparator
                .comparingInt(EdgeSlots::lowSlot)
                .thenComparingInt(EdgeSlots::highSlot)
                .thenComparingInt(EdgeSlots::weight));
        int maxHighSlot = ordered.stream().mapToInt(EdgeSlots::highSlot).max().orElse(0);
        FenwickLong counts = new FenwickLong(maxHighSlot + 2);
        FenwickLong weights = new FenwickLong(maxHighSlot + 2);
        long previousCount = 0L;
        long previousWeight = 0L;
        long crossings = 0L;
        long weightedCost = 0L;

        int index = 0;
        while (index < ordered.size()) {
            int lowSlot = ordered.get(index).lowSlot();
            int end = index;
            while (end < ordered.size() && ordered.get(end).lowSlot() == lowSlot) end++;

            // Primero consulta todo el grupo. Aristas con el mismo slot bajo comparten extremo
            // y no se consideran cruzadas entre sí.
            for (int cursor = index; cursor < end; cursor++) {
                EdgeSlots edge = ordered.get(cursor);
                long greaterCount = previousCount - counts.prefixSum(edge.highSlot());
                long greaterWeight = previousWeight - weights.prefixSum(edge.highSlot());
                crossings += greaterCount;
                weightedCost += (long) edge.weight() * greaterWeight;
            }
            for (int cursor = index; cursor < end; cursor++) {
                EdgeSlots edge = ordered.get(cursor);
                counts.add(edge.highSlot(), 1L);
                weights.add(edge.highSlot(), edge.weight());
                previousCount++;
                previousWeight += edge.weight();
            }
            index = end;
        }
        return new CrossingScore(crossings, weightedCost);
    }

    private static List<WeightedEdge> edgesFor(
            List<List<String>> layers,
            List<UmlClassRelation> relations
    ) {
        Set<String> ids = new HashSet<>();
        layers.forEach(ids::addAll);
        ArrayList<WeightedEdge> edges = new ArrayList<>();
        for (UmlClassRelation relation : relations == null ? List.<UmlClassRelation>of() : relations) {
            if (relation == null) continue;
            if (!ids.contains(relation.sourceClassId()) || !ids.contains(relation.targetClassId())) continue;
            if (relation.sourceClassId().equals(relation.targetClassId())) continue;
            edges.add(new WeightedEdge(
                    relation.sourceClassId(),
                    relation.targetClassId(),
                    relationWeight(relation.kind())));
        }
        return List.copyOf(edges);
    }

    private static int relationWeight(UmlRelationKind kind) {
        if (kind == null) return 1;
        return switch (kind) {
            case INHERITANCE -> 9;
            case IMPLEMENTATION -> 8;
            case COMPOSITION -> 7;
            case AGGREGATION -> 6;
            case ASSOCIATION -> 3;
            case DEPENDENCY -> 1;
        };
    }

    private static List<List<String>> normalizeLayers(List<List<String>> layers) {
        ArrayList<List<String>> result = new ArrayList<>();
        Set<String> seen = new HashSet<>();
        for (List<String> layer : layers == null ? List.<List<String>>of() : layers) {
            ArrayList<String> normalized = new ArrayList<>();
            for (String id : layer == null ? List.<String>of() : layer) {
                if (id == null || id.isBlank() || !seen.add(id)) continue;
                normalized.add(id);
            }
            if (!normalized.isEmpty()) result.add(normalized);
        }
        return deepCopy(result);
    }

    private static Map<String, Integer> originalOrder(List<List<String>> layers) {
        LinkedHashMap<String, Integer> result = new LinkedHashMap<>();
        int index = 0;
        for (List<String> layer : layers) {
            for (String id : layer) result.putIfAbsent(id, index++);
        }
        return Map.copyOf(result);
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

    private static void swap(List<String> values, int a, int b) {
        String tmp = values.get(a);
        values.set(a, values.get(b));
        values.set(b, tmp);
    }

    private static double normalized(int index, int size) {
        return size <= 1 ? 0.0 : index / (double) (size - 1);
    }


    private static final class FenwickLong {
        private final long[] tree;

        private FenwickLong(int size) {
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

    private record Slot(int level, int index, int layerSize) { }
    private record LayerPair(int lowLevel, int highLevel) { }
    private record EdgeSlots(int lowSlot, int highSlot, int weight) { }
    private record WeightedEdge(String sourceId, String targetId, int weight) { }
    private record WeightedNeighbor(String id, int weight) { }
    private record WeightedPosition(double position, int weight) { }

    private record CrossingScore(long crossings, long weightedCost) {
        private boolean betterThan(CrossingScore other) {
            if (other == null) return true;
            int crossingOrder = Long.compare(crossings, other.crossings);
            return crossingOrder < 0
                    || (crossingOrder == 0 && weightedCost < other.weightedCost);
        }
    }

    private record ReferenceIndex(
            Map<String, List<WeightedNeighbor>> predecessorsById,
            Map<String, List<WeightedNeighbor>> successorsById
    ) {
        private static ReferenceIndex from(List<WeightedEdge> edges) {
            Map<String, List<WeightedNeighbor>> predecessors = new HashMap<>();
            Map<String, List<WeightedNeighbor>> successors = new HashMap<>();
            for (WeightedEdge edge : edges) {
                predecessors.computeIfAbsent(edge.targetId(), ignored -> new ArrayList<>())
                        .add(new WeightedNeighbor(edge.sourceId(), edge.weight()));
                successors.computeIfAbsent(edge.sourceId(), ignored -> new ArrayList<>())
                        .add(new WeightedNeighbor(edge.targetId(), edge.weight()));
                // El orden visual puede estar invertido respecto al sentido semántico; para
                // cruces globales conviene que ambos extremos conozcan al vecino.
                predecessors.computeIfAbsent(edge.sourceId(), ignored -> new ArrayList<>())
                        .add(new WeightedNeighbor(edge.targetId(), edge.weight()));
                successors.computeIfAbsent(edge.targetId(), ignored -> new ArrayList<>())
                        .add(new WeightedNeighbor(edge.sourceId(), edge.weight()));
            }
            return new ReferenceIndex(copy(predecessors), copy(successors));
        }

        private List<WeightedNeighbor> predecessors(String id) {
            return predecessorsById.getOrDefault(id, List.of());
        }

        private List<WeightedNeighbor> successors(String id) {
            return successorsById.getOrDefault(id, List.of());
        }

        private static Map<String, List<WeightedNeighbor>> copy(Map<String, List<WeightedNeighbor>> source) {
            HashMap<String, List<WeightedNeighbor>> result = new HashMap<>();
            source.forEach((key, value) -> result.put(key, List.copyOf(value)));
            return Map.copyOf(result);
        }
    }
}
