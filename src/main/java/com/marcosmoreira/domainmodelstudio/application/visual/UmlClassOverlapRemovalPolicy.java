package com.marcosmoreira.domainmodelstudio.application.visual;

import com.marcosmoreira.domainmodelstudio.domain.diagram.DiagramElementId;
import com.marcosmoreira.domainmodelstudio.domain.layout.DiagramPoint;
import java.util.ArrayList;
import java.util.Comparator;
import java.util.HashMap;
import java.util.LinkedHashMap;
import java.util.LinkedHashSet;
import java.util.List;
import java.util.Map;
import java.util.TreeMap;

/**
 * Elimina solapamientos residuales entre cajas UML sin destruir el orden jerárquico.
 *
 * <p>Para cientos de clases usa un índice espacial uniforme: las colisiones se consultan
 * únicamente en las celdas tocadas por el rectángulo candidato, evitando el barrido lineal
 * sobre todos los nodos ya colocados. Los contenedores de módulo se excluyen porque su
 * solapamiento con las clases hijas es intencional.</p>
 */
public final class UmlClassOverlapRemovalPolicy {

    private static final int ORDER_BUCKET = 1000;
    private static final int MAX_PASSES_PER_NODE = 256;
    private static final double CELL_SIZE = 360.0;

    public Map<DiagramElementId, DiagramPoint> resolve(
            List<VisualNodeReference> references,
            Map<DiagramElementId, DiagramPoint> initialPositions,
            double horizontalGap,
            double verticalGap
    ) {
        List<VisualNodeReference> safeReferences = references == null ? List.of() : references;
        Map<DiagramElementId, DiagramPoint> safePositions = initialPositions == null ? Map.of() : initialPositions;
        double safeHorizontalGap = Math.max(0.0, horizontalGap);
        double safeVerticalGap = Math.max(0.0, verticalGap);

        LinkedHashMap<DiagramElementId, DiagramPoint> resolved = new LinkedHashMap<>(safePositions);
        TreeMap<Integer, List<VisualNodeReference>> byGroup = new TreeMap<>();
        for (VisualNodeReference reference : safeReferences) {
            if (!isClass(reference) || !resolved.containsKey(reference.layoutId())) continue;
            byGroup.computeIfAbsent(groupIndex(reference), ignored -> new ArrayList<>()).add(reference);
        }

        for (List<VisualNodeReference> group : byGroup.values()) {
            resolveGroup(group, resolved, safeHorizontalGap, safeVerticalGap);
        }
        return Map.copyOf(resolved);
    }

    private static void resolveGroup(
            List<VisualNodeReference> references,
            Map<DiagramElementId, DiagramPoint> positions,
            double horizontalGap,
            double verticalGap
    ) {
        List<VisualNodeReference> ordered = references.stream().sorted(nodeOrder()).toList();
        SpatialIndex placed = new SpatialIndex();
        int ordinal = 0;
        for (VisualNodeReference reference : ordered) {
            DiagramPoint initial = positions.get(reference.layoutId());
            if (initial == null) continue;
            double x = initial.x();
            double y = initial.y();
            int passes = 0;
            while (passes++ < MAX_PASSES_PER_NODE) {
                PlacedNode collision = placed.firstCollision(reference, x, y, horizontalGap, verticalGap);
                if (collision == null) break;
                if (sameHierarchyLevel(reference, collision.reference())) {
                    x = collision.right() + horizontalGap;
                } else if (isBelow(reference, collision.reference())) {
                    y = collision.bottom() + verticalGap;
                } else {
                    double rightX = collision.right() + horizontalGap;
                    double downY = collision.bottom() + verticalGap;
                    if (Math.max(0.0, rightX - x) <= Math.max(0.0, downY - y)) x = rightX;
                    else y = downY;
                }
            }
            DiagramPoint position = DiagramPoint.of(x, y);
            positions.put(reference.layoutId(), position);
            placed.add(new PlacedNode(reference, x, y, ordinal++));
        }
    }

    private static boolean overlaps(
            VisualNodeReference reference,
            double x,
            double y,
            PlacedNode other,
            double horizontalGap,
            double verticalGap
    ) {
        double right = x + reference.preferredWidth();
        double bottom = y + reference.preferredHeight();
        return x < other.right() + horizontalGap
                && right + horizontalGap > other.x()
                && y < other.bottom() + verticalGap
                && bottom + verticalGap > other.y();
    }

    private static Comparator<VisualNodeReference> nodeOrder() {
        return Comparator
                .comparingDouble((VisualNodeReference node) -> node.hasPackedCoordinates()
                        ? node.packedY() : Double.MAX_VALUE)
                .thenComparingDouble(node -> node.hasPackedCoordinates()
                        ? node.packedX() : Double.MAX_VALUE)
                .thenComparingInt(node -> node.hasHierarchyCoordinates()
                        ? node.hierarchyLevel() : Integer.MAX_VALUE)
                .thenComparingInt(node -> node.hasHierarchyCoordinates()
                        ? node.hierarchySlot() : Integer.MAX_VALUE)
                .thenComparingInt(VisualNodeReference::orderIndex)
                .thenComparing(node -> node.layoutId().value());
    }

    private static boolean sameHierarchyLevel(VisualNodeReference a, VisualNodeReference b) {
        return a.hasHierarchyCoordinates() && b.hasHierarchyCoordinates()
                && a.hierarchyLevel() == b.hierarchyLevel();
    }

    private static boolean isBelow(VisualNodeReference current, VisualNodeReference other) {
        return current.hasHierarchyCoordinates() && other.hasHierarchyCoordinates()
                && current.hierarchyLevel() > other.hierarchyLevel();
    }

    private static boolean isClass(VisualNodeReference reference) {
        return reference != null && reference.layoutId().value().startsWith("uml-class:");
    }

    private static int groupIndex(VisualNodeReference reference) {
        return Math.max(0, reference.orderIndex()) / ORDER_BUCKET;
    }

    private static int cell(double coordinate) {
        return (int) Math.floor(coordinate / CELL_SIZE);
    }

    private record Cell(int x, int y) { }

    private record PlacedNode(VisualNodeReference reference, double x, double y, int ordinal) {
        double right() { return x + reference.preferredWidth(); }
        double bottom() { return y + reference.preferredHeight(); }
    }

    private static final class SpatialIndex {
        private final Map<Cell, List<PlacedNode>> nodesByCell = new HashMap<>();

        private void add(PlacedNode node) {
            int minX = cell(node.x());
            int maxX = cell(node.right());
            int minY = cell(node.y());
            int maxY = cell(node.bottom());
            for (int x = minX; x <= maxX; x++) {
                for (int y = minY; y <= maxY; y++) {
                    nodesByCell.computeIfAbsent(new Cell(x, y), ignored -> new ArrayList<>()).add(node);
                }
            }
        }

        private PlacedNode firstCollision(
                VisualNodeReference reference,
                double x,
                double y,
                double horizontalGap,
                double verticalGap
        ) {
            double right = x + reference.preferredWidth();
            double bottom = y + reference.preferredHeight();
            int minX = cell(x - horizontalGap);
            int maxX = cell(right + horizontalGap);
            int minY = cell(y - verticalGap);
            int maxY = cell(bottom + verticalGap);
            LinkedHashSet<PlacedNode> candidates = new LinkedHashSet<>();
            for (int cellX = minX; cellX <= maxX; cellX++) {
                for (int cellY = minY; cellY <= maxY; cellY++) {
                    candidates.addAll(nodesByCell.getOrDefault(new Cell(cellX, cellY), List.of()));
                }
            }
            return candidates.stream()
                    .sorted(Comparator.comparingInt(PlacedNode::ordinal))
                    .filter(other -> overlaps(reference, x, y, other, horizontalGap, verticalGap))
                    .findFirst()
                    .orElse(null);
        }
    }
}
