package com.marcosmoreira.domainmodelstudio.application.visual;

import com.marcosmoreira.domainmodelstudio.domain.freegraph.FreeGraphDocument;
import com.marcosmoreira.domainmodelstudio.domain.freegraph.FreeGraphEdge;
import com.marcosmoreira.domainmodelstudio.domain.freegraph.FreeGraphNode;
import java.util.LinkedHashMap;
import java.util.List;
import java.util.Map;

/** Layout determinista de fuerzas: repulsión entre nodos y atracción por aristas. */
public final class ForceDirectedGraphLayoutPolicy {
    private static final double MARGIN = 80.0;
    private static final int MAX_ITERATIONS = 140;

    public Map<String, Position> positions(FreeGraphDocument document) {
        if (document == null || document.nodes().isEmpty()) return Map.of();
        List<FreeGraphNode> nodes = document.nodes().stream().sorted(java.util.Comparator.comparing(FreeGraphNode::id)).toList();
        int count = nodes.size();
        double area = Math.max(1_100.0 * 780.0, count * 340.0 * 270.0);
        double width = Math.sqrt(area * 1.4);
        double height = area / width;
        double ideal = Math.sqrt(area / count);
        double[] x = new double[count];
        double[] y = new double[count];
        Map<String, Integer> indexById = new LinkedHashMap<>();
        for (int i = 0; i < count; i++) {
            double angle = -Math.PI / 2.0 + 2.0 * Math.PI * i / Math.max(1, count);
            double radius = Math.min(width, height) * (count == 1 ? 0.0 : 0.34);
            x[i] = width / 2.0 + Math.cos(angle) * radius;
            y[i] = height / 2.0 + Math.sin(angle) * radius;
            indexById.put(nodes.get(i).id(), i);
        }
        int iterations = iterationBudget(count);
        for (int iteration = 0; iteration < iterations; iteration++) {
            double[] dx = new double[count];
            double[] dy = new double[count];
            repel(count, ideal, x, y, dx, dy);
            attract(document.edges(), indexById, ideal, x, y, dx, dy);
            double temperature = Math.max(2.0, Math.min(width, height) * 0.12 * (1.0 - iteration / (double) iterations));
            for (int i = 0; i < count; i++) {
                double length = Math.max(0.0001, Math.hypot(dx[i], dy[i]));
                x[i] = clamp(x[i] + dx[i] / length * Math.min(length, temperature), MARGIN, width - MARGIN);
                y[i] = clamp(y[i] + dy[i] / length * Math.min(length, temperature), MARGIN, height - MARGIN);
            }
        }
        Map<String, Position> result = new LinkedHashMap<>();
        for (int i = 0; i < count; i++) result.put(nodes.get(i).id(), new Position(x[i], y[i]));
        return new DisconnectedGraphPackingPolicy().pack(document, result);
    }

    static int iterationBudget(int nodeCount) {
        if (nodeCount >= 600) return 42;
        if (nodeCount >= 250) return 76;
        return MAX_ITERATIONS;
    }

    private static void repel(int count, double ideal, double[] x, double[] y, double[] dx, double[] dy) {
        for (int left = 0; left < count; left++) for (int right = left + 1; right < count; right++) {
            double vx = x[left] - x[right];
            double vy = y[left] - y[right];
            double distance = Math.max(1.0, Math.hypot(vx, vy));
            double force = ideal * ideal / distance;
            double fx = vx / distance * force;
            double fy = vy / distance * force;
            dx[left] += fx; dy[left] += fy; dx[right] -= fx; dy[right] -= fy;
        }
    }

    private static void attract(List<FreeGraphEdge> edges, Map<String, Integer> indexes, double ideal,
                                double[] x, double[] y, double[] dx, double[] dy) {
        for (FreeGraphEdge edge : edges) {
            Integer source = indexes.get(edge.sourceNodeId());
            Integer target = indexes.get(edge.targetNodeId());
            if (source == null || target == null || source.equals(target)) continue;
            double vx = x[source] - x[target];
            double vy = y[source] - y[target];
            double distance = Math.max(1.0, Math.hypot(vx, vy));
            double force = distance * distance / ideal;
            double fx = vx / distance * force;
            double fy = vy / distance * force;
            dx[source] -= fx; dy[source] -= fy; dx[target] += fx; dy[target] += fy;
        }
    }

    private static double clamp(double value, double minimum, double maximum) {
        return Math.max(minimum, Math.min(maximum, value));
    }

    public record Position(double x, double y) { }
}
