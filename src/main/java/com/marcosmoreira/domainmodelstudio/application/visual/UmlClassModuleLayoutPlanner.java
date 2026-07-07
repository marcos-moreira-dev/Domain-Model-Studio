package com.marcosmoreira.domainmodelstudio.application.visual;

import com.marcosmoreira.domainmodelstudio.domain.diagram.DiagramElementId;
import com.marcosmoreira.domainmodelstudio.domain.layout.DiagramPoint;
import java.util.ArrayList;
import java.util.Comparator;
import java.util.LinkedHashMap;
import java.util.List;
import java.util.Map;
import java.util.TreeMap;

/**
 * Empaqueta módulos UML con tamaños reales y una relación ancho/alto adaptativa.
 * Conserva el orden semántico de los grupos y coloca las clases después de fijar
 * la geometría global de cada módulo.
 */
final class UmlClassModuleLayoutPlanner {

    private static final int ORDER_BUCKET = 1000;
    private static final double START_X = 80.0;
    private static final double START_Y = 64.0;
    private static final double MODULE_GAP_X = 180.0;
    private static final double MODULE_GAP_Y = 170.0;
    private static final double CLASS_START_X = 48.0;
    private static final double CLASS_START_Y = 92.0;
    private static final double CLASS_GAP_X = 72.0;
    private static final double CLASS_GAP_Y = 72.0;
    private static final double TARGET_ASPECT = 1.72;
    private static final double[] WIDTH_MULTIPLIERS = {0.72, 0.88, 1.0, 1.18, 1.38, 1.65};

    private final UmlClassPackedPlacementSupport packedPlacement = new UmlClassPackedPlacementSupport();
    private final UmlClassHierarchicalPlacementSupport hierarchyPlacement =
            new UmlClassHierarchicalPlacementSupport();
    private final UmlClassOverlapRemovalPolicy overlapRemoval = new UmlClassOverlapRemovalPolicy();

    Map<DiagramElementId, DiagramPoint> positionsFor(List<VisualNodeReference> references) {
        List<VisualNodeReference> safe = references == null ? List.of() : references;
        if (safe.isEmpty()) return Map.of();

        Groups groups = groupReferences(safe);
        List<GroupFootprint> footprints = footprints(groups);
        Packing packing = bestPacking(footprints);
        LinkedHashMap<DiagramElementId, DiagramPoint> positions = new LinkedHashMap<>();
        for (PlacedGroup placed : packing.groups()) {
            VisualNodeReference module = groups.modulesByGroup().get(placed.groupIndex());
            if (module != null) {
                positions.put(module.layoutId(), DiagramPoint.of(placed.x(), placed.y()));
            }
            addClassPositions(
                    positions,
                    placed.x(),
                    placed.y(),
                    groups.classesByGroup().getOrDefault(placed.groupIndex(), List.of()));
        }
        return overlapRemoval.resolve(safe, positions, Math.max(24.0, CLASS_GAP_X * 0.40),
                Math.max(30.0, CLASS_GAP_Y * 0.50));
    }

    private Groups groupReferences(List<VisualNodeReference> references) {
        TreeMap<Integer, VisualNodeReference> modules = new TreeMap<>();
        TreeMap<Integer, List<VisualNodeReference>> classes = new TreeMap<>();
        for (VisualNodeReference reference : references) {
            int group = groupIndex(reference);
            if (localIndex(reference) == 0 && isModule(reference)) {
                modules.put(group, reference);
            } else {
                classes.computeIfAbsent(group, ignored -> new ArrayList<>()).add(reference);
            }
        }
        classes.values().forEach(group -> group.sort(Comparator
                .comparingInt(VisualNodeReference::orderIndex)
                .thenComparing(reference -> reference.layoutId().value())));
        return new Groups(modules, classes);
    }

    private List<GroupFootprint> footprints(Groups groups) {
        TreeMap<Integer, Boolean> ids = new TreeMap<>();
        groups.modulesByGroup().keySet().forEach(id -> ids.put(id, Boolean.TRUE));
        groups.classesByGroup().keySet().forEach(id -> ids.put(id, Boolean.TRUE));
        ArrayList<GroupFootprint> result = new ArrayList<>();
        for (Integer group : ids.keySet()) {
            VisualNodeReference module = groups.modulesByGroup().get(group);
            GridSize classSize = classGridSize(groups.classesByGroup().getOrDefault(group, List.of()));
            double childrenWidth = classSize.width() + CLASS_START_X * 2.0;
            double childrenHeight = classSize.height() + CLASS_START_Y + CLASS_START_X;
            result.add(new GroupFootprint(
                    group,
                    Math.max(module == null ? 0.0 : module.preferredWidth(), childrenWidth),
                    Math.max(module == null ? 0.0 : module.preferredHeight(), childrenHeight)));
        }
        return List.copyOf(result);
    }

    private Packing bestPacking(List<GroupFootprint> groups) {
        if (groups.isEmpty()) return new Packing(List.of(), 0.0, 0.0);
        double totalArea = groups.stream()
                .mapToDouble(group -> (group.width() + MODULE_GAP_X) * (group.height() + MODULE_GAP_Y))
                .sum();
        double widest = groups.stream().mapToDouble(GroupFootprint::width).max().orElse(1.0);
        double baseWidth = Math.max(widest, Math.sqrt(Math.max(1.0, totalArea) * TARGET_ASPECT));

        Packing best = null;
        double bestScore = Double.MAX_VALUE;
        for (double multiplier : WIDTH_MULTIPLIERS) {
            Packing candidate = packRows(groups, Math.max(widest, baseWidth * multiplier));
            double score = packingScore(candidate, totalArea);
            if (best == null || score < bestScore - 1.0e-9) {
                best = candidate;
                bestScore = score;
            }
        }
        return best == null ? packRows(groups, baseWidth) : best;
    }

    private static Packing packRows(List<GroupFootprint> groups, double targetWidth) {
        ArrayList<PlacedGroup> placed = new ArrayList<>();
        double x = 0.0;
        double y = 0.0;
        double rowHeight = 0.0;
        double maxRight = 0.0;
        for (GroupFootprint group : groups.stream().sorted(Comparator.comparingInt(GroupFootprint::groupIndex)).toList()) {
            if (x > 0.0 && x + group.width() > targetWidth) {
                x = 0.0;
                y += rowHeight + MODULE_GAP_Y;
                rowHeight = 0.0;
            }
            placed.add(new PlacedGroup(group.groupIndex(), START_X + x, START_Y + y,
                    group.width(), group.height()));
            maxRight = Math.max(maxRight, x + group.width());
            rowHeight = Math.max(rowHeight, group.height());
            x += group.width() + MODULE_GAP_X;
        }
        return new Packing(List.copyOf(placed), maxRight, y + rowHeight);
    }

    private static double packingScore(Packing packing, double totalArea) {
        double width = Math.max(1.0, packing.width());
        double height = Math.max(1.0, packing.height());
        double aspectPenalty = Math.abs(Math.log((width / height) / TARGET_ASPECT));
        double boundingArea = width * height;
        double wastePenalty = Math.max(0.0, boundingArea - totalArea) / Math.max(1.0, boundingArea);
        double verticalPenalty = height > width * 1.35 ? (height / width - 1.35) * 0.70 : 0.0;
        return aspectPenalty + wastePenalty * 0.18 + verticalPenalty;
    }

    private void addClassPositions(
            Map<DiagramElementId, DiagramPoint> positions,
            double groupX,
            double groupY,
            List<VisualNodeReference> classes
    ) {
        if (classes == null || classes.isEmpty()) return;
        double x = groupX + CLASS_START_X;
        double y = groupY + CLASS_START_Y;
        if (classes.stream().anyMatch(VisualNodeReference::hasPackedCoordinates)) {
            packedPlacement.addPositions(positions, x, y, classes);
        } else if (classes.stream().anyMatch(VisualNodeReference::hasHierarchyCoordinates)) {
            hierarchyPlacement.addPositions(positions, x, y, CLASS_GAP_X, CLASS_GAP_Y, classes);
        } else {
            hierarchyPlacement.addLegacyPositions(positions, x, y, CLASS_GAP_X, CLASS_GAP_Y, classes);
        }
    }

    private GridSize classGridSize(List<VisualNodeReference> classes) {
        if (classes == null || classes.isEmpty()) return new GridSize(0.0, 0.0);
        UmlClassHierarchicalGridSize size;
        if (classes.stream().anyMatch(VisualNodeReference::hasPackedCoordinates)) {
            size = packedPlacement.measure(classes);
        } else if (classes.stream().anyMatch(VisualNodeReference::hasHierarchyCoordinates)) {
            size = hierarchyPlacement.measure(classes, CLASS_GAP_X, CLASS_GAP_Y);
        } else {
            size = hierarchyPlacement.measureLegacy(classes, CLASS_GAP_X, CLASS_GAP_Y);
        }
        return new GridSize(size.width(), size.height());
    }

    private static boolean isModule(VisualNodeReference reference) {
        return reference != null && reference.layoutId().value().startsWith("uml-module:");
    }

    private static int groupIndex(VisualNodeReference reference) {
        return Math.max(0, reference.orderIndex()) / ORDER_BUCKET;
    }

    private static int localIndex(VisualNodeReference reference) {
        return Math.max(0, reference.orderIndex()) % ORDER_BUCKET;
    }

    private record Groups(
            Map<Integer, VisualNodeReference> modulesByGroup,
            Map<Integer, List<VisualNodeReference>> classesByGroup
    ) { }

    private record GroupFootprint(int groupIndex, double width, double height) { }
    private record PlacedGroup(int groupIndex, double x, double y, double width, double height) { }
    private record Packing(List<PlacedGroup> groups, double width, double height) { }
    private record GridSize(double width, double height) { }
}
