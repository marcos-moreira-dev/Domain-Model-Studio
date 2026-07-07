package com.marcosmoreira.domainmodelstudio.application.visual;

import com.marcosmoreira.domainmodelstudio.domain.diagram.DiagramElementId;
import com.marcosmoreira.domainmodelstudio.domain.layout.DiagramPoint;
import java.util.ArrayList;
import java.util.Comparator;
import java.util.List;
import java.util.Map;
import java.util.TreeMap;

/** Posiciona referencias UML por nivel/slot sin cargar el generador visual general. */
final class UmlClassHierarchicalPlacementSupport {

    void addPositions(
            Map<DiagramElementId, DiagramPoint> positions,
            double startX,
            double startY,
            double columnGap,
            double rowGap,
            List<VisualNodeReference> classes
    ) {
        TreeMap<Integer, List<VisualNodeReference>> byLevel = layers(classes);
        double y = startY;
        for (List<VisualNodeReference> layer : byLevel.values()) {
            double x = startX;
            double layerHeight = 0.0;
            for (VisualNodeReference node : layer) {
                positions.put(node.layoutId(), DiagramPoint.of(x, y));
                x += node.preferredWidth() + columnGap;
                layerHeight = Math.max(layerHeight, node.preferredHeight());
            }
            y += layerHeight + rowGap;
        }
    }

    UmlClassHierarchicalGridSize measure(
            List<VisualNodeReference> classes,
            double columnGap,
            double rowGap
    ) {
        TreeMap<Integer, List<VisualNodeReference>> byLevel = layers(classes);
        double width = 0.0;
        double height = 0.0;
        int layerIndex = 0;
        for (List<VisualNodeReference> layer : byLevel.values()) {
            double layerWidth = 0.0;
            double layerHeight = 0.0;
            for (int index = 0; index < layer.size(); index++) {
                VisualNodeReference node = layer.get(index);
                if (index > 0) layerWidth += columnGap;
                layerWidth += node.preferredWidth();
                layerHeight = Math.max(layerHeight, node.preferredHeight());
            }
            width = Math.max(width, layerWidth);
            if (layerIndex++ > 0) height += rowGap;
            height += layerHeight;
        }
        return new UmlClassHierarchicalGridSize(width, height);
    }


    void addLegacyPositions(
            Map<DiagramElementId, DiagramPoint> positions,
            double startX,
            double startY,
            double columnGap,
            double rowGap,
            List<VisualNodeReference> classes
    ) {
        List<VisualNodeReference> ordered = classes.stream()
                .sorted(Comparator.comparingInt(VisualNodeReference::orderIndex))
                .toList();
        int columns = legacyColumns(ordered.size());
        double[] widths = columnWidths(ordered, columns);
        double[] heights = rowHeights(ordered, columns);
        for (int index = 0; index < ordered.size(); index++) {
            int column = index % columns;
            int row = index / columns;
            positions.put(ordered.get(index).layoutId(), DiagramPoint.of(
                    startX + sum(widths, column) + column * columnGap,
                    startY + sum(heights, row) + row * rowGap));
        }
    }

    UmlClassHierarchicalGridSize measureLegacy(
            List<VisualNodeReference> classes,
            double columnGap,
            double rowGap
    ) {
        List<VisualNodeReference> ordered = classes.stream()
                .sorted(Comparator.comparingInt(VisualNodeReference::orderIndex))
                .toList();
        int columns = legacyColumns(ordered.size());
        double[] widths = columnWidths(ordered, columns);
        double[] heights = rowHeights(ordered, columns);
        return new UmlClassHierarchicalGridSize(
                sum(widths, widths.length) + Math.max(0, widths.length - 1) * columnGap,
                sum(heights, heights.length) + Math.max(0, heights.length - 1) * rowGap);
    }

    private static int legacyColumns(int classCount) {
        if (classCount <= 4) return 1;
        if (classCount <= 14) return 2;
        return 3;
    }

    private static double[] columnWidths(List<VisualNodeReference> nodes, int columns) {
        double[] widths = new double[Math.max(1, columns)];
        for (int index = 0; index < nodes.size(); index++) {
            int column = index % widths.length;
            widths[column] = Math.max(widths[column], nodes.get(index).preferredWidth());
        }
        return widths;
    }

    private static double[] rowHeights(List<VisualNodeReference> nodes, int columns) {
        int count = Math.max(1, (int) Math.ceil(nodes.size() / (double) Math.max(1, columns)));
        double[] heights = new double[count];
        for (int index = 0; index < nodes.size(); index++) {
            int row = index / Math.max(1, columns);
            heights[row] = Math.max(heights[row], nodes.get(index).preferredHeight());
        }
        return heights;
    }

    private static double sum(double[] values, int endExclusive) {
        double total = 0.0;
        for (int index = 0; index < Math.min(values.length, endExclusive); index++) total += values[index];
        return total;
    }

    private static TreeMap<Integer, List<VisualNodeReference>> layers(List<VisualNodeReference> classes) {
        TreeMap<Integer, List<VisualNodeReference>> byLevel = new TreeMap<>();
        for (VisualNodeReference node : classes) {
            int level = node.hasHierarchyCoordinates() ? node.hierarchyLevel() : Integer.MAX_VALUE;
            byLevel.computeIfAbsent(level, ignored -> new ArrayList<>()).add(node);
        }
        byLevel.values().forEach(layer -> layer.sort(Comparator
                .comparingInt((VisualNodeReference node) -> node.hasHierarchyCoordinates()
                        ? node.hierarchySlot() : Integer.MAX_VALUE)
                .thenComparingInt(VisualNodeReference::orderIndex)));
        return byLevel;
    }
}
