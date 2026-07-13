package com.marcosmoreira.domainmodelstudio.presentation.interactivecanvas;

import java.util.ArrayList;
import java.util.Collection;
import java.util.HashMap;
import java.util.LinkedHashSet;
import java.util.List;
import java.util.Map;
import java.util.Set;

/** Índice uniforme inmutable para reducir candidatos geométricos en lienzos grandes. */
public final class CanvasSpatialIndex<T> {

    private static final double DEFAULT_CELL_SIZE = 640.0;
    private final Map<Long, List<Entry<T>>> cells;

    private CanvasSpatialIndex(Map<Long, List<Entry<T>>> cells) {
        this.cells = cells;
    }

    public static <T> CanvasSpatialIndex<T> build(Collection<Entry<T>> entries) {
        Map<Long, List<Entry<T>>> mutable = new HashMap<>();
        if (entries != null) {
            for (Entry<T> entry : entries) add(mutable, entry);
        }
        Map<Long, List<Entry<T>>> frozen = new HashMap<>();
        mutable.forEach((key, value) -> frozen.put(key, List.copyOf(value)));
        return new CanvasSpatialIndex<>(Map.copyOf(frozen));
    }

    public List<T> query(CanvasBounds area) {
        if (area == null || cells.isEmpty()) return List.of();
        Set<Entry<T>> candidates = new LinkedHashSet<>();
        visitCells(area, key -> candidates.addAll(cells.getOrDefault(key, List.of())));
        List<T> result = new ArrayList<>();
        for (Entry<T> candidate : candidates) {
            if (candidate.bounds().intersects(area)) result.add(candidate.value());
        }
        return List.copyOf(result);
    }

    private static <T> void add(Map<Long, List<Entry<T>>> cells, Entry<T> entry) {
        if (entry == null || entry.bounds() == null || entry.value() == null) return;
        visitCells(entry.bounds(), key -> cells.computeIfAbsent(key, ignored -> new ArrayList<>()).add(entry));
    }

    private static void visitCells(CanvasBounds bounds, java.util.function.LongConsumer visitor) {
        int minX = cell(bounds.x());
        int maxX = cell(bounds.right());
        int minY = cell(bounds.y());
        int maxY = cell(bounds.bottom());
        for (int x = minX; x <= maxX; x++) {
            for (int y = minY; y <= maxY; y++) visitor.accept(key(x, y));
        }
    }

    private static int cell(double coordinate) {
        return (int) Math.floor(coordinate / DEFAULT_CELL_SIZE);
    }

    private static long key(int x, int y) {
        return ((long) x << 32) ^ (y & 0xffffffffL);
    }

    public record Entry<T>(T value, CanvasBounds bounds) {
    }
}
