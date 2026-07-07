package com.marcosmoreira.domainmodelstudio.application.layout;

import com.marcosmoreira.domainmodelstudio.domain.layout.DiagramPoint;
import java.util.ArrayList;
import java.util.LinkedHashSet;
import java.util.List;
import java.util.Locale;
import java.util.Set;

/**
 * Reserva segmentos ya usados por un lote de rutas ortogonales.
 *
 * <p>La reserva no cambia la semántica de las aristas. Su única responsabilidad es
 * aportar coste geométrico al siguiente ruteo: separa paralelas, penaliza cruces y
 * permite reutilizar un tramo como trunk solo cuando ambas rutas comparten tipo
 * semántico y una clave de trunk explícita.</p>
 */
public final class OrthogonalRouteReservationMap {

    private static final double EPSILON = 0.001;
    private static final double NEAR_PARALLEL_DISTANCE = 18.0;
    private static final double MAX_TRUNK_BONUS = 180.0;

    private final List<ReservedSegment> reserved = new ArrayList<>();

    public void reserve(List<DiagramPoint> route, String semanticKind, Set<String> trunkKeys) {
        String kind = normalize(semanticKind);
        Set<String> keys = normalizedKeys(trunkKeys);
        for (DiagramPointPair segment : segments(route)) {
            if (!segment.isHorizontal() && !segment.isVertical()) continue;
            if (length(segment) <= EPSILON) continue;
            reserved.add(new ReservedSegment(segment, kind, keys));
        }
    }

    public double penalty(List<DiagramPoint> route, String semanticKind, Set<String> trunkKeys) {
        if (reserved.isEmpty()) return 0.0;
        String kind = normalize(semanticKind);
        Set<String> keys = normalizedKeys(trunkKeys);
        double penalty = 0.0;
        double trunkBonus = 0.0;
        for (DiagramPointPair candidate : segments(route)) {
            if (!candidate.isHorizontal() && !candidate.isVertical()) continue;
            for (ReservedSegment occupied : reserved) {
                DiagramPointPair existing = occupied.segment();
                boolean sameKind = kind.equals(occupied.semanticKind());
                boolean sharedTrunk = sameKind && intersects(keys, occupied.trunkKeys());
                double overlap = collinearOverlap(candidate, existing);
                if (overlap > EPSILON) {
                    if (sharedTrunk) {
                        trunkBonus += Math.min(90.0, 10.0 + overlap * 0.16);
                    } else if (sameKind) {
                        penalty += 210.0 + overlap * 0.34;
                    } else {
                        penalty += 760.0 + overlap * 1.10;
                    }
                    continue;
                }
                double nearOverlap = nearParallelOverlap(candidate, existing);
                if (nearOverlap > EPSILON) {
                    penalty += sameKind ? 78.0 + nearOverlap * 0.10 : 220.0 + nearOverlap * 0.22;
                    continue;
                }
                if (perpendicularIntersection(candidate, existing)) {
                    penalty += sameKind ? 125.0 : 360.0;
                }
            }
        }
        return penalty - Math.min(MAX_TRUNK_BONUS, trunkBonus);
    }

    /** Candidatos laterales para abrir carriles junto a segmentos verticales ocupados. */
    public List<Double> verticalLaneCandidates(double gap) {
        double safeGap = Math.max(6.0, gap);
        LinkedHashSet<Double> candidates = new LinkedHashSet<>();
        for (ReservedSegment entry : reserved) {
            if (!entry.segment().isVertical()) continue;
            double x = entry.segment().start().x();
            candidates.add(x - safeGap);
            candidates.add(x + safeGap);
        }
        return List.copyOf(candidates);
    }

    /** Candidatos laterales para abrir carriles junto a segmentos horizontales ocupados. */
    public List<Double> horizontalLaneCandidates(double gap) {
        double safeGap = Math.max(6.0, gap);
        LinkedHashSet<Double> candidates = new LinkedHashSet<>();
        for (ReservedSegment entry : reserved) {
            if (!entry.segment().isHorizontal()) continue;
            double y = entry.segment().start().y();
            candidates.add(y - safeGap);
            candidates.add(y + safeGap);
        }
        return List.copyOf(candidates);
    }

    public int reservedSegmentCount() {
        return reserved.size();
    }

    private static List<DiagramPointPair> segments(List<DiagramPoint> route) {
        List<DiagramPoint> safe = route == null ? List.of() : route;
        if (safe.size() < 2) return List.of();
        ArrayList<DiagramPointPair> result = new ArrayList<>();
        for (int index = 0; index < safe.size() - 1; index++) {
            result.add(new DiagramPointPair(safe.get(index), safe.get(index + 1)));
        }
        return result;
    }

    private static double collinearOverlap(DiagramPointPair first, DiagramPointPair second) {
        if (first.isHorizontal() && second.isHorizontal()
                && Math.abs(first.start().y() - second.start().y()) <= EPSILON) {
            return intervalOverlap(first.start().x(), first.end().x(), second.start().x(), second.end().x());
        }
        if (first.isVertical() && second.isVertical()
                && Math.abs(first.start().x() - second.start().x()) <= EPSILON) {
            return intervalOverlap(first.start().y(), first.end().y(), second.start().y(), second.end().y());
        }
        return 0.0;
    }

    private static double nearParallelOverlap(DiagramPointPair first, DiagramPointPair second) {
        if (first.isHorizontal() && second.isHorizontal()) {
            double distance = Math.abs(first.start().y() - second.start().y());
            if (distance <= EPSILON || distance > NEAR_PARALLEL_DISTANCE) return 0.0;
            return intervalOverlap(first.start().x(), first.end().x(), second.start().x(), second.end().x());
        }
        if (first.isVertical() && second.isVertical()) {
            double distance = Math.abs(first.start().x() - second.start().x());
            if (distance <= EPSILON || distance > NEAR_PARALLEL_DISTANCE) return 0.0;
            return intervalOverlap(first.start().y(), first.end().y(), second.start().y(), second.end().y());
        }
        return 0.0;
    }

    private static boolean perpendicularIntersection(DiagramPointPair first, DiagramPointPair second) {
        DiagramPointPair horizontal = first.isHorizontal() ? first : second.isHorizontal() ? second : null;
        DiagramPointPair vertical = first.isVertical() ? first : second.isVertical() ? second : null;
        if (horizontal == null || vertical == null) return false;
        double hx1 = Math.min(horizontal.start().x(), horizontal.end().x());
        double hx2 = Math.max(horizontal.start().x(), horizontal.end().x());
        double vy1 = Math.min(vertical.start().y(), vertical.end().y());
        double vy2 = Math.max(vertical.start().y(), vertical.end().y());
        double x = vertical.start().x();
        double y = horizontal.start().y();
        return x >= hx1 - EPSILON && x <= hx2 + EPSILON
                && y >= vy1 - EPSILON && y <= vy2 + EPSILON;
    }

    private static double intervalOverlap(double a1, double a2, double b1, double b2) {
        double left = Math.max(Math.min(a1, a2), Math.min(b1, b2));
        double right = Math.min(Math.max(a1, a2), Math.max(b1, b2));
        return Math.max(0.0, right - left);
    }

    private static double length(DiagramPointPair segment) {
        return Math.abs(segment.end().x() - segment.start().x())
                + Math.abs(segment.end().y() - segment.start().y());
    }

    private static boolean intersects(Set<String> first, Set<String> second) {
        if (first.isEmpty() || second.isEmpty()) return false;
        for (String key : first) {
            if (second.contains(key)) return true;
        }
        return false;
    }

    private static Set<String> normalizedKeys(Set<String> values) {
        if (values == null || values.isEmpty()) return Set.of();
        LinkedHashSet<String> normalized = new LinkedHashSet<>();
        values.stream().map(OrthogonalRouteReservationMap::normalize)
                .filter(value -> !value.isBlank())
                .sorted()
                .forEach(normalized::add);
        return Set.copyOf(normalized);
    }

    private static String normalize(String value) {
        return value == null ? "" : value.strip().toUpperCase(Locale.ROOT);
    }

    private record ReservedSegment(
            DiagramPointPair segment,
            String semanticKind,
            Set<String> trunkKeys
    ) {
        ReservedSegment {
            trunkKeys = Set.copyOf(trunkKeys == null ? Set.of() : trunkKeys);
        }
    }
}
