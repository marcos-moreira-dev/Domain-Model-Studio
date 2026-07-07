package com.marcosmoreira.domainmodelstudio.application.layout;

import com.marcosmoreira.domainmodelstudio.domain.diagram.DiagramElementId;
import com.marcosmoreira.domainmodelstudio.domain.layout.DiagramPoint;
import java.util.ArrayList;
import java.util.Comparator;
import java.util.LinkedHashMap;
import java.util.LinkedHashSet;
import java.util.List;
import java.util.Locale;
import java.util.Map;
import java.util.Set;

/** Genera y puntúa canales ortogonales libres de obstáculos de forma determinista. */
final class OrthogonalRouteCandidatePlanner {

    private static final double EPSILON = 0.001;
    private static final int MAX_CHANNELS_PER_AXIS = 24;
    private static final double BEND_PENALTY = 18.0;

    List<DiagramPoint> bestRoute(
            DiagramPoint start,
            DiagramPoint end,
            DiagramObstacleMap obstacleMap,
            Set<DiagramElementId> excludedIds,
            double nodeMargin,
            double routeMargin
    ) {
        return bestRoute(start, end, obstacleMap, excludedIds, nodeMargin, routeMargin,
                null, "", Set.of());
    }

    List<DiagramPoint> bestRoute(
            DiagramPoint start,
            DiagramPoint end,
            DiagramObstacleMap obstacleMap,
            Set<DiagramElementId> excludedIds,
            double nodeMargin,
            double routeMargin,
            OrthogonalRouteReservationMap reservations,
            String semanticKind,
            Set<String> trunkKeys
    ) {
        List<DiagramNodeBounds> obstacles = obstacleMap.boundsExcluding(excludedIds).stream()
                .sorted(Comparator.comparingDouble(DiagramNodeBounds::x)
                        .thenComparingDouble(DiagramNodeBounds::y)
                        .thenComparing(bounds -> bounds.elementId().value()))
                .toList();
        double safeRouteMargin = Math.max(12.0, routeMargin);
        List<Double> xChannels = channelsX(start, end, obstacles, safeRouteMargin, reservations);
        List<Double> yChannels = channelsY(start, end, obstacles, safeRouteMargin, reservations);

        LinkedHashMap<String, List<DiagramPoint>> candidates = new LinkedHashMap<>();
        add(candidates, List.of(start, end));
        add(candidates, List.of(start, DiagramPoint.of(end.x(), start.y()), end));
        add(candidates, List.of(start, DiagramPoint.of(start.x(), end.y()), end));
        for (double x : xChannels) {
            add(candidates, List.of(start, DiagramPoint.of(x, start.y()), DiagramPoint.of(x, end.y()), end));
        }
        for (double y : yChannels) {
            add(candidates, List.of(start, DiagramPoint.of(start.x(), y), DiagramPoint.of(end.x(), y), end));
        }
        for (double x : xChannels) {
            for (double y : yChannels) {
                add(candidates, List.of(
                        start,
                        DiagramPoint.of(x, start.y()),
                        DiagramPoint.of(x, y),
                        DiagramPoint.of(end.x(), y),
                        end));
                add(candidates, List.of(
                        start,
                        DiagramPoint.of(start.x(), y),
                        DiagramPoint.of(x, y),
                        DiagramPoint.of(x, end.y()),
                        end));
            }
        }

        return candidates.values().stream()
                .filter(this::orthogonal)
                .filter(route -> !obstacleMap.routeCrossesObstacle(segments(route), excludedIds, nodeMargin))
                .min(Comparator.<List<DiagramPoint>>comparingDouble(
                                route -> score(route, reservations, semanticKind, trunkKeys))
                        .thenComparing(this::signature))
                .orElseGet(() -> externalFallback(start, end, obstacles, safeRouteMargin));
    }

    private static List<Double> channelsX(
            DiagramPoint start,
            DiagramPoint end,
            List<DiagramNodeBounds> obstacles,
            double margin,
            OrthogonalRouteReservationMap reservations
    ) {
        LinkedHashSet<Double> channels = new LinkedHashSet<>();
        channels.add(start.x());
        channels.add(end.x());
        double min = Math.min(start.x(), end.x());
        double max = Math.max(start.x(), end.x());
        for (DiagramNodeBounds obstacle : obstacles) {
            channels.add(obstacle.x() - margin);
            channels.add(obstacle.right() + margin);
            min = Math.min(min, obstacle.x());
            max = Math.max(max, obstacle.right());
        }
        channels.add(min - margin);
        channels.add(max + margin);
        if (reservations != null) {
            channels.addAll(reservations.verticalLaneCandidates(Math.max(10.0, margin * 0.55)));
        }
        return nearestChannels(channels, (start.x() + end.x()) / 2.0);
    }

    private static List<Double> channelsY(
            DiagramPoint start,
            DiagramPoint end,
            List<DiagramNodeBounds> obstacles,
            double margin,
            OrthogonalRouteReservationMap reservations
    ) {
        LinkedHashSet<Double> channels = new LinkedHashSet<>();
        channels.add(start.y());
        channels.add(end.y());
        double min = Math.min(start.y(), end.y());
        double max = Math.max(start.y(), end.y());
        for (DiagramNodeBounds obstacle : obstacles) {
            channels.add(obstacle.y() - margin);
            channels.add(obstacle.bottom() + margin);
            min = Math.min(min, obstacle.y());
            max = Math.max(max, obstacle.bottom());
        }
        channels.add(min - margin);
        channels.add(max + margin);
        if (reservations != null) {
            channels.addAll(reservations.horizontalLaneCandidates(Math.max(10.0, margin * 0.55)));
        }
        return nearestChannels(channels, (start.y() + end.y()) / 2.0);
    }

    private static List<Double> nearestChannels(Set<Double> channels, double center) {
        return channels.stream()
                .filter(Double::isFinite)
                .sorted(Comparator.comparingDouble((Double value) -> Math.abs(value - center)).thenComparingDouble(Double::doubleValue))
                .limit(MAX_CHANNELS_PER_AXIS)
                .toList();
    }

    private static void add(Map<String, List<DiagramPoint>> candidates, List<DiagramPoint> route) {
        List<DiagramPoint> simplified = simplify(route);
        candidates.putIfAbsent(signatureOf(simplified), simplified);
    }

    private static List<DiagramPoint> simplify(List<DiagramPoint> route) {
        ArrayList<DiagramPoint> cleaned = new ArrayList<>();
        for (DiagramPoint point : route) {
            if (cleaned.isEmpty() || !same(cleaned.get(cleaned.size() - 1), point)) {
                cleaned.add(point);
            }
        }
        boolean changed = true;
        while (changed && cleaned.size() > 2) {
            changed = false;
            for (int index = 1; index < cleaned.size() - 1; index++) {
                DiagramPoint previous = cleaned.get(index - 1);
                DiagramPoint current = cleaned.get(index);
                DiagramPoint next = cleaned.get(index + 1);
                if (collinear(previous, current, next)) {
                    cleaned.remove(index);
                    changed = true;
                    break;
                }
            }
        }
        return List.copyOf(cleaned);
    }

    private boolean orthogonal(List<DiagramPoint> route) {
        return segments(route).stream().allMatch(segment -> segment.isHorizontal() || segment.isVertical());
    }

    private double score(
            List<DiagramPoint> route,
            OrthogonalRouteReservationMap reservations,
            String semanticKind,
            Set<String> trunkKeys
    ) {
        double length = 0.0;
        for (DiagramPointPair segment : segments(route)) {
            length += Math.abs(segment.end().x() - segment.start().x())
                    + Math.abs(segment.end().y() - segment.start().y());
        }
        double networkCost = reservations == null ? 0.0 : reservations.penalty(route, semanticKind, trunkKeys);
        return length + Math.max(0, route.size() - 2) * BEND_PENALTY + networkCost;
    }

    private String signature(List<DiagramPoint> route) {
        return signatureOf(route);
    }

    private static String signatureOf(List<DiagramPoint> route) {
        StringBuilder builder = new StringBuilder();
        for (DiagramPoint point : route) {
            if (!builder.isEmpty()) builder.append('|');
            builder.append(String.format(Locale.ROOT, "%.3f,%.3f", point.x(), point.y()));
        }
        return builder.toString();
    }

    private static List<DiagramPointPair> segments(List<DiagramPoint> route) {
        ArrayList<DiagramPointPair> segments = new ArrayList<>();
        for (int index = 0; index < route.size() - 1; index++) {
            segments.add(new DiagramPointPair(route.get(index), route.get(index + 1)));
        }
        return segments;
    }

    private static List<DiagramPoint> externalFallback(
            DiagramPoint start,
            DiagramPoint end,
            List<DiagramNodeBounds> obstacles,
            double margin
    ) {
        double upper = Math.min(start.y(), end.y()) - margin;
        for (DiagramNodeBounds obstacle : obstacles) {
            upper = Math.min(upper, obstacle.y() - margin);
        }
        return simplify(List.of(
                start,
                DiagramPoint.of(start.x(), upper),
                DiagramPoint.of(end.x(), upper),
                end));
    }

    private static boolean same(DiagramPoint first, DiagramPoint second) {
        return Math.abs(first.x() - second.x()) <= EPSILON && Math.abs(first.y() - second.y()) <= EPSILON;
    }

    private static boolean collinear(DiagramPoint a, DiagramPoint b, DiagramPoint c) {
        return (Math.abs(a.x() - b.x()) <= EPSILON && Math.abs(b.x() - c.x()) <= EPSILON)
                || (Math.abs(a.y() - b.y()) <= EPSILON && Math.abs(b.y() - c.y()) <= EPSILON);
    }
}
