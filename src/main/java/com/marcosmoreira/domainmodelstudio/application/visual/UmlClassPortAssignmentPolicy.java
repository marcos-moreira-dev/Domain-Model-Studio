package com.marcosmoreira.domainmodelstudio.application.visual;

import com.marcosmoreira.domainmodelstudio.application.layout.DiagramObstacleMap;
import com.marcosmoreira.domainmodelstudio.application.layout.LayoutAnchorResolver;
import com.marcosmoreira.domainmodelstudio.domain.diagram.DiagramElementId;
import com.marcosmoreira.domainmodelstudio.domain.layout.AnchorSide;
import com.marcosmoreira.domainmodelstudio.domain.layout.DiagramPoint;
import com.marcosmoreira.domainmodelstudio.domain.layout.NodeLayout;
import java.util.ArrayList;
import java.util.Comparator;
import java.util.EnumMap;
import java.util.HashMap;
import java.util.LinkedHashMap;
import java.util.LinkedHashSet;
import java.util.List;
import java.util.Locale;
import java.util.Map;
import java.util.Set;

/**
 * Asigna puertos N/S/E/O globalmente antes de rutear relaciones UML.
 *
 * <p>La selección es greedy determinista y procesa primero relaciones estructurales fuertes.
 * La función de coste combina distancia, dirección relativa, semántica UML, congestión de
 * lado, obstáculos inmediatos y retroceso contra la orientación jerárquica.</p>
 */
public final class UmlClassPortAssignmentPolicy {

    private static final List<AnchorSide> SIDES = List.of(
            AnchorSide.TOP, AnchorSide.RIGHT, AnchorSide.BOTTOM, AnchorSide.LEFT);
    private static final double PORT_EXIT_DISTANCE = 42.0;
    private static final double OBSTACLE_MARGIN = 10.0;

    public Map<DiagramElementId, UmlClassPortAssignment> assign(
            List<VisualConnectorReference> references,
            Map<DiagramElementId, NodeLayout> nodesById,
            DiagramObstacleMap obstacleMap
    ) {
        VisualLayoutCancellation.check();
        List<VisualConnectorReference> safeReferences = references == null ? List.of() : references;
        Map<DiagramElementId, NodeLayout> safeNodes = nodesById == null ? Map.of() : nodesById;
        DiagramObstacleMap safeObstacles = obstacleMap == null
                ? DiagramObstacleMap.fromNodes(List.copyOf(safeNodes.values()))
                : obstacleMap;

        Map<DiagramElementId, EnumMap<AnchorSide, Integer>> congestion = new HashMap<>();
        LinkedHashMap<DiagramElementId, UmlClassPortAssignment> result = new LinkedHashMap<>();
        safeReferences.stream()
                .filter(UmlClassPortAssignmentPolicy::isUmlRelation)
                .sorted(Comparator
                        .comparingInt((VisualConnectorReference ref) -> semanticPriority(ref.semanticKind()))
                        .thenComparing(ref -> ref.layoutId().value()))
                .forEach(reference -> {
                    VisualLayoutCancellation.check();
                    NodeLayout source = safeNodes.get(reference.sourceLayoutId());
                    NodeLayout target = safeNodes.get(reference.targetLayoutId());
                    if (source == null || target == null) return;
                    UmlClassPortAssignment assignment = bestAssignment(
                            reference, source, target, safeNodes, safeObstacles, congestion);
                    result.put(reference.layoutId(), assignment);
                    increment(congestion, source.elementId(), assignment.sourceSide());
                    increment(congestion, target.elementId(), assignment.targetSide());
                });
        return Map.copyOf(result);
    }

    UmlClassPortAssignment assignOne(
            VisualConnectorReference reference,
            NodeLayout source,
            NodeLayout target,
            Map<DiagramElementId, NodeLayout> nodesById,
            DiagramObstacleMap obstacleMap
    ) {
        return bestAssignment(reference, source, target,
                nodesById == null ? Map.of() : nodesById,
                obstacleMap == null ? DiagramObstacleMap.fromNodes(List.of(source, target)) : obstacleMap,
                new HashMap<>());
    }

    private static UmlClassPortAssignment bestAssignment(
            VisualConnectorReference reference,
            NodeLayout source,
            NodeLayout target,
            Map<DiagramElementId, NodeLayout> nodesById,
            DiagramObstacleMap obstacles,
            Map<DiagramElementId, EnumMap<AnchorSide, Integer>> congestion
    ) {
        UmlClassPortAssignment best = null;
        for (AnchorSide sourceSide : SIDES) {
            for (AnchorSide targetSide : SIDES) {
                double cost = assignmentCost(reference, source, target, sourceSide, targetSide,
                        nodesById, obstacles, congestion);
                UmlClassPortAssignment candidate = new UmlClassPortAssignment(sourceSide, targetSide, cost);
                if (best == null || candidate.cost() < best.cost() - 1.0e-9
                        || (Math.abs(candidate.cost() - best.cost()) <= 1.0e-9
                        && lexical(candidate).compareTo(lexical(best)) < 0)) {
                    best = candidate;
                }
            }
        }
        return best == null
                ? new UmlClassPortAssignment(AnchorSide.AUTO, AnchorSide.AUTO, Double.MAX_VALUE)
                : best;
    }

    private static double assignmentCost(
            VisualConnectorReference reference,
            NodeLayout source,
            NodeLayout target,
            AnchorSide sourceSide,
            AnchorSide targetSide,
            Map<DiagramElementId, NodeLayout> nodesById,
            DiagramObstacleMap obstacles,
            Map<DiagramElementId, EnumMap<AnchorSide, Integer>> congestion
    ) {
        VisualLayoutCancellation.check();
        DiagramPoint start = LayoutAnchorResolver.anchorPoint(source, sourceSide, target);
        DiagramPoint end = LayoutAnchorResolver.anchorPoint(target, targetSide, source);
        double cost = manhattan(start, end);

        AnchorSide preferredSource = LayoutAnchorResolver.sideFacing(source, target);
        AnchorSide preferredTarget = LayoutAnchorResolver.sideFacing(target, source);
        cost += sideDeviationPenalty(sourceSide, preferredSource);
        cost += sideDeviationPenalty(targetSide, preferredTarget);

        int sourceCongestion = congestion(congestion, source.elementId(), sourceSide);
        int targetCongestion = congestion(congestion, target.elementId(), targetSide);
        cost += 145.0 * sourceCongestion * sourceCongestion;
        cost += 145.0 * targetCongestion * targetCongestion;

        Set<DiagramElementId> excluded = new LinkedHashSet<>();
        excluded.add(source.elementId());
        excluded.add(target.elementId());
        if (exitSegmentBlocked(start, sourceSide, obstacles, excluded)) cost += 2600.0;
        if (exitSegmentBlocked(end, targetSide, obstacles, excluded)) cost += 2600.0;
        cost += orthogonalObstaclePenalty(start, end, obstacles, excluded);

        String kind = normalize(reference.semanticKind());
        if (isHierarchy(kind)) {
            cost += hierarchyPenalty(source, target, sourceSide, targetSide);
        } else if (isStrongStructural(kind)) {
            cost += 35.0 * turnsEstimate(sourceSide, targetSide);
        }

        // Penaliza puertos que apuntan inmediatamente hacia el interior de otro nodo cercano.
        cost += immediateNeighborPenalty(start, sourceSide, source.elementId(), nodesById);
        cost += immediateNeighborPenalty(end, targetSide, target.elementId(), nodesById);
        return cost;
    }

    private static double hierarchyPenalty(
            NodeLayout source,
            NodeLayout target,
            AnchorSide sourceSide,
            AnchorSide targetSide
    ) {
        double sourceCenterY = source.y() + source.height() / 2.0;
        double targetCenterY = target.y() + target.height() / 2.0;
        boolean targetAbove = targetCenterY < sourceCenterY;
        AnchorSide desiredSource = targetAbove ? AnchorSide.TOP : AnchorSide.BOTTOM;
        AnchorSide desiredTarget = targetAbove ? AnchorSide.BOTTOM : AnchorSide.TOP;
        double penalty = 0.0;
        if (sourceSide != desiredSource) penalty += 950.0;
        if (targetSide != desiredTarget) penalty += 950.0;
        if (!vertical(sourceSide)) penalty += 420.0;
        if (!vertical(targetSide)) penalty += 420.0;
        return penalty;
    }

    private static double sideDeviationPenalty(AnchorSide actual, AnchorSide preferred) {
        if (actual == preferred) return 0.0;
        if (opposite(actual) == preferred) return 420.0;
        return 120.0;
    }

    private static double orthogonalObstaclePenalty(
            DiagramPoint start,
            DiagramPoint end,
            DiagramObstacleMap obstacles,
            Set<DiagramElementId> excluded
    ) {
        boolean horizontalThenVertical = obstacles.horizontalSegmentCrossesObstacle(
                start.x(), end.x(), start.y(), excluded, OBSTACLE_MARGIN)
                || obstacles.verticalSegmentCrossesObstacle(
                end.x(), start.y(), end.y(), excluded, OBSTACLE_MARGIN);
        boolean verticalThenHorizontal = obstacles.verticalSegmentCrossesObstacle(
                start.x(), start.y(), end.y(), excluded, OBSTACLE_MARGIN)
                || obstacles.horizontalSegmentCrossesObstacle(
                start.x(), end.x(), end.y(), excluded, OBSTACLE_MARGIN);
        if (!horizontalThenVertical || !verticalThenHorizontal) return 0.0;
        return 3200.0;
    }

    private static boolean exitSegmentBlocked(
            DiagramPoint anchor,
            AnchorSide side,
            DiagramObstacleMap obstacles,
            Set<DiagramElementId> excluded
    ) {
        DiagramPoint exit = translated(anchor, side, PORT_EXIT_DISTANCE);
        return switch (side) {
            case LEFT, RIGHT -> obstacles.horizontalSegmentCrossesObstacle(
                    anchor.x(), exit.x(), anchor.y(), excluded, OBSTACLE_MARGIN);
            case TOP, BOTTOM -> obstacles.verticalSegmentCrossesObstacle(
                    anchor.x(), anchor.y(), exit.y(), excluded, OBSTACLE_MARGIN);
            default -> false;
        };
    }

    private static double immediateNeighborPenalty(
            DiagramPoint anchor,
            AnchorSide side,
            DiagramElementId ownerId,
            Map<DiagramElementId, NodeLayout> nodesById
    ) {
        DiagramPoint probe = translated(anchor, side, PORT_EXIT_DISTANCE * 1.5);
        for (NodeLayout node : nodesById.values()) {
            if (node.elementId().equals(ownerId) || !node.visible()) continue;
            if (probe.x() >= node.x() - 8.0 && probe.x() <= node.x() + node.width() + 8.0
                    && probe.y() >= node.y() - 8.0 && probe.y() <= node.y() + node.height() + 8.0) {
                return 1800.0;
            }
        }
        return 0.0;
    }

    private static DiagramPoint translated(DiagramPoint point, AnchorSide side, double distance) {
        return switch (side) {
            case LEFT -> DiagramPoint.of(point.x() - distance, point.y());
            case RIGHT -> DiagramPoint.of(point.x() + distance, point.y());
            case TOP -> DiagramPoint.of(point.x(), point.y() - distance);
            case BOTTOM -> DiagramPoint.of(point.x(), point.y() + distance);
            default -> point;
        };
    }

    private static int turnsEstimate(AnchorSide source, AnchorSide target) {
        return vertical(source) == vertical(target) ? 1 : 2;
    }

    private static boolean vertical(AnchorSide side) {
        return side == AnchorSide.TOP || side == AnchorSide.BOTTOM;
    }

    private static AnchorSide opposite(AnchorSide side) {
        return switch (side) {
            case LEFT -> AnchorSide.RIGHT;
            case RIGHT -> AnchorSide.LEFT;
            case TOP -> AnchorSide.BOTTOM;
            case BOTTOM -> AnchorSide.TOP;
            default -> side;
        };
    }

    private static double manhattan(DiagramPoint a, DiagramPoint b) {
        return Math.abs(a.x() - b.x()) + Math.abs(a.y() - b.y());
    }

    private static int congestion(
            Map<DiagramElementId, EnumMap<AnchorSide, Integer>> congestion,
            DiagramElementId nodeId,
            AnchorSide side
    ) {
        return congestion.getOrDefault(nodeId, new EnumMap<>(AnchorSide.class)).getOrDefault(side, 0);
    }

    private static void increment(
            Map<DiagramElementId, EnumMap<AnchorSide, Integer>> congestion,
            DiagramElementId nodeId,
            AnchorSide side
    ) {
        congestion.computeIfAbsent(nodeId, ignored -> new EnumMap<>(AnchorSide.class))
                .merge(side, 1, Integer::sum);
    }

    private static String lexical(UmlClassPortAssignment assignment) {
        return assignment.sourceSide().name() + ":" + assignment.targetSide().name();
    }

    private static boolean isUmlRelation(VisualConnectorReference reference) {
        return reference != null && reference.layoutId().value().startsWith("uml-relation:");
    }

    private static int semanticPriority(String semanticKind) {
        String kind = normalize(semanticKind);
        return switch (kind) {
            case "INHERITANCE" -> 0;
            case "IMPLEMENTATION" -> 1;
            case "COMPOSITION" -> 2;
            case "AGGREGATION" -> 3;
            case "ASSOCIATION" -> 4;
            case "DEPENDENCY" -> 5;
            default -> 6;
        };
    }

    private static boolean isHierarchy(String kind) {
        return "INHERITANCE".equals(kind) || "IMPLEMENTATION".equals(kind);
    }

    private static boolean isStrongStructural(String kind) {
        return "COMPOSITION".equals(kind) || "AGGREGATION".equals(kind);
    }

    private static String normalize(String value) {
        return value == null ? "" : value.strip().toUpperCase(Locale.ROOT);
    }
}
