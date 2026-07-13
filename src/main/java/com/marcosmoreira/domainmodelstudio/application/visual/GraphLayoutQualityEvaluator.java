package com.marcosmoreira.domainmodelstudio.application.visual;

import java.util.*;

/** Puntúa candidatos: solapamientos dominan, luego cruces, longitud y superficie. */
final class GraphLayoutQualityEvaluator {
    private static final int MAX_EDGE_PAIR_EVALUATIONS = 300_000;

    GraphLayoutResult evaluate(GraphLayoutRequest request,
                               Map<String, ForceDirectedGraphLayoutPolicy.Position> positions) {
        Map<String, GraphLayoutNode> nodes = new HashMap<>();
        request.nodes().forEach(node -> nodes.put(node.id(), node));
        int overlaps = countOverlaps(request.nodes(), positions);
        int crossings = countCrossings(request.edges(), nodes, positions);
        double length = totalLength(request.edges(), nodes, positions);
        double area = boundingArea(request.nodes(), positions);
        double score = overlaps * 1_000_000_000.0 + crossings * 100_000.0 + length + area * 0.0005;
        return new GraphLayoutResult(positions, crossings, overlaps, length, score);
    }

    private static int countOverlaps(List<GraphLayoutNode> nodes,
                                     Map<String, ForceDirectedGraphLayoutPolicy.Position> positions) {
        int count = 0;
        for (int left = 0; left < nodes.size(); left++) for (int right = left + 1; right < nodes.size(); right++) {
            GraphLayoutNode a = nodes.get(left), b = nodes.get(right);
            var pa = positions.get(a.id()); var pb = positions.get(b.id());
            if (pa != null && pb != null && overlaps(a, pa, b, pb)) count++;
        }
        return count;
    }

    private static boolean overlaps(GraphLayoutNode a, ForceDirectedGraphLayoutPolicy.Position pa,
                                    GraphLayoutNode b, ForceDirectedGraphLayoutPolicy.Position pb) {
        return pa.x() < pb.x() + b.width() && pa.x() + a.width() > pb.x()
                && pa.y() < pb.y() + b.height() && pa.y() + a.height() > pb.y();
    }

    private static int countCrossings(List<GraphLayoutEdge> edges, Map<String, GraphLayoutNode> nodes,
                                      Map<String, ForceDirectedGraphLayoutPolicy.Position> positions) {
        int count = 0;
        int evaluated = 0;
        outer:
        for (int left = 0; left < edges.size(); left++) for (int right = left + 1; right < edges.size(); right++) {
            if (++evaluated > MAX_EDGE_PAIR_EVALUATIONS) break outer;
            GraphLayoutEdge a = edges.get(left), b = edges.get(right);
            if (sharesEndpoint(a, b)) continue;
            double[] first = segment(a, nodes, positions), second = segment(b, nodes, positions);
            if (first != null && second != null && intersects(first, second)) count++;
        }
        return count;
    }

    private static double totalLength(List<GraphLayoutEdge> edges, Map<String, GraphLayoutNode> nodes,
                                      Map<String, ForceDirectedGraphLayoutPolicy.Position> positions) {
        double total = 0.0;
        for (GraphLayoutEdge edge : edges) {
            double[] segment = segment(edge, nodes, positions);
            if (segment != null) total += Math.hypot(segment[2] - segment[0], segment[3] - segment[1]);
        }
        return total;
    }

    private static double[] segment(GraphLayoutEdge edge, Map<String, GraphLayoutNode> nodes,
                                    Map<String, ForceDirectedGraphLayoutPolicy.Position> positions) {
        GraphLayoutNode source = nodes.get(edge.sourceId()), target = nodes.get(edge.targetId());
        var a = positions.get(edge.sourceId()); var b = positions.get(edge.targetId());
        if (source == null || target == null || a == null || b == null) return null;
        return new double[]{a.x() + source.width() / 2.0, a.y() + source.height() / 2.0,
                b.x() + target.width() / 2.0, b.y() + target.height() / 2.0};
    }

    private static boolean sharesEndpoint(GraphLayoutEdge a, GraphLayoutEdge b) {
        return a.sourceId().equals(b.sourceId()) || a.sourceId().equals(b.targetId())
                || a.targetId().equals(b.sourceId()) || a.targetId().equals(b.targetId());
    }

    private static boolean intersects(double[] a, double[] b) {
        double o1 = orientation(a[0], a[1], a[2], a[3], b[0], b[1]);
        double o2 = orientation(a[0], a[1], a[2], a[3], b[2], b[3]);
        double o3 = orientation(b[0], b[1], b[2], b[3], a[0], a[1]);
        double o4 = orientation(b[0], b[1], b[2], b[3], a[2], a[3]);
        return (o1 > 0) != (o2 > 0) && (o3 > 0) != (o4 > 0);
    }

    private static double orientation(double ax, double ay, double bx, double by, double cx, double cy) {
        return (bx - ax) * (cy - ay) - (by - ay) * (cx - ax);
    }

    private static double boundingArea(List<GraphLayoutNode> nodes,
                                       Map<String, ForceDirectedGraphLayoutPolicy.Position> positions) {
        double maxX = 1.0, maxY = 1.0;
        for (GraphLayoutNode node : nodes) {
            var point = positions.get(node.id());
            if (point != null) { maxX = Math.max(maxX, point.x() + node.width()); maxY = Math.max(maxY, point.y() + node.height()); }
        }
        return maxX * maxY;
    }
}
