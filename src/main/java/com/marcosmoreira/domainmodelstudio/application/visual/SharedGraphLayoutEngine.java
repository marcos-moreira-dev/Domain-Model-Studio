package com.marcosmoreira.domainmodelstudio.application.visual;

import java.util.*;

/** Motor común: componentes, SCC, barridos baricéntricos, fuerzas y empaquetado. */
public final class SharedGraphLayoutEngine {
    private static final double MARGIN = 80.0;
    private static final double COMPONENT_GAP = 220.0;
    private static final int MAX_EXACT_ORGANIC_NODES = 700;
    private final GraphLayoutQualityEvaluator evaluator = new GraphLayoutQualityEvaluator();

    public GraphLayoutResult layout(GraphLayoutRequest request) {
        return layout(request, true);
    }

    GraphLayoutResult layoutWithoutProgress(GraphLayoutRequest request) {
        return layout(request, false);
    }

    private GraphLayoutResult layout(GraphLayoutRequest request, boolean reportProgress) {
        Objects.requireNonNull(request, "request");
        if (reportProgress) VisualLayoutProgress.report("Analizando componentes del grafo…", 0.08);
        if (request.nodes().isEmpty()) return evaluator.evaluate(request, Map.of());
        List<Set<String>> components = weakComponents(request);
        Map<String, ForceDirectedGraphLayoutPolicy.Position> packed = packComponents(request, components, reportProgress);
        return evaluator.evaluate(request, packed);
    }

    private Map<String, ForceDirectedGraphLayoutPolicy.Position> packComponents(
            GraphLayoutRequest request, List<Set<String>> components, boolean reportProgress) {
        List<ComponentPlacement> placements = new ArrayList<>();
        for (int componentIndex = 0; componentIndex < components.size(); componentIndex++) {
            Set<String> ids = components.get(componentIndex);
            checkInterrupted();
            if (reportProgress) VisualLayoutProgress.report(
                        "Organizando componente " + (componentIndex + 1) + " de " + components.size() + "…",
                        0.12 + 0.48 * componentIndex / Math.max(1.0, components.size()));
            GraphLayoutRequest subset = subset(request, ids);
            Map<String, ForceDirectedGraphLayoutPolicy.Position> local = request.mode() == GraphLayoutRequest.Mode.ORGANIC
                    && subset.nodes().size() <= MAX_EXACT_ORGANIC_NODES
                    ? organic(subset) : bestHierarchical(subset);
            placements.add(normalizedPlacement(subset.nodes(), local));
        }
        if (reportProgress) VisualLayoutProgress.report("Empaquetando componentes del grafo…", 0.64);
        double totalArea = placements.stream().mapToDouble(item -> item.width() * item.height()).sum();
        double targetWidth = Math.max(1_200.0, Math.sqrt(Math.max(1.0, totalArea)) * 1.55);
        Map<String, ForceDirectedGraphLayoutPolicy.Position> result = new LinkedHashMap<>();
        double cursorX = MARGIN, cursorY = MARGIN, rowHeight = 0.0;
        for (ComponentPlacement placement : placements) {
            if (cursorX > MARGIN && cursorX + placement.width() > targetWidth) {
                cursorX = MARGIN; cursorY += rowHeight + COMPONENT_GAP; rowHeight = 0.0;
            }
            for (var entry : placement.positions().entrySet()) {
                result.put(entry.getKey(), new ForceDirectedGraphLayoutPolicy.Position(
                        cursorX + entry.getValue().x(), cursorY + entry.getValue().y()));
            }
            cursorX += placement.width() + COMPONENT_GAP;
            rowHeight = Math.max(rowHeight, placement.height());
        }
        if (reportProgress) VisualLayoutProgress.report("Evaluando distribución del grafo…", 0.70);
        return Map.copyOf(result);
    }

    private Map<String, ForceDirectedGraphLayoutPolicy.Position> bestHierarchical(GraphLayoutRequest request) {
        GraphLayoutResult best = null;
        int[] candidates = request.nodes().size() > 280
                ? new int[]{request.targetRows()}
                : request.nodes().size() > 120
                ? new int[]{Math.max(3, request.targetRows() - 1), request.targetRows() + 1}
                : new int[]{Math.max(3, request.targetRows() - 2), request.targetRows(), request.targetRows() + 2};
        for (int rows : candidates) {
            checkInterrupted();
            Map<String, ForceDirectedGraphLayoutPolicy.Position> positions = hierarchical(request, rows);
            GraphLayoutResult evaluated = evaluator.evaluate(request, positions);
            if (best == null || evaluated.score() < best.score()) best = evaluated;
        }
        return best == null ? Map.of() : best.positions();
    }

    private Map<String, ForceDirectedGraphLayoutPolicy.Position> hierarchical(GraphLayoutRequest request, int targetRows) {
        Map<String, GraphLayoutNode> nodes = nodesById(request.nodes());
        Map<String, Integer> layers = assignedLayers(request, nodes.keySet());
        Map<Integer, List<GraphLayoutNode>> ordered = new TreeMap<>();
        request.nodes().forEach(node -> ordered.computeIfAbsent(layers.getOrDefault(node.id(), 0), ignored -> new ArrayList<>()).add(node));
        ordered.values().forEach(list -> list.sort(Comparator.comparingInt(GraphLayoutNode::semanticLane).thenComparing(GraphLayoutNode::id)));
        minimizeCrossings(ordered, request.edges());
        return coordinates(ordered, request, targetRows);
    }

    private static Map<String, Integer> assignedLayers(GraphLayoutRequest request, Set<String> ids) {
        Map<String, Integer> component = new GraphStronglyConnectedComponents(ids, request.edges()).componentByNode();
        Map<Integer, Set<Integer>> outgoing = new HashMap<>();
        Map<Integer, Integer> indegree = new HashMap<>();
        component.values().forEach(id -> { outgoing.putIfAbsent(id, new TreeSet<>()); indegree.putIfAbsent(id, 0); });
        for (GraphLayoutEdge edge : request.edges()) {
            if (!edge.directed()) continue;
            Integer source = component.get(edge.sourceId()), target = component.get(edge.targetId());
            if (source == null || target == null || source.equals(target) || !outgoing.get(source).add(target)) continue;
            indegree.merge(target, 1, Integer::sum);
        }
        ArrayDeque<Integer> queue = new ArrayDeque<>();
        indegree.entrySet().stream().filter(entry -> entry.getValue() == 0).map(Map.Entry::getKey).sorted().forEach(queue::add);
        Map<Integer, Integer> componentLayer = new HashMap<>();
        queue.forEach(id -> componentLayer.put(id, 0));
        while (!queue.isEmpty()) {
            int source = queue.removeFirst();
            for (int target : outgoing.getOrDefault(source, Set.of())) {
                componentLayer.merge(target, componentLayer.getOrDefault(source, 0) + 1, Math::max);
                if (indegree.merge(target, -1, Integer::sum) == 0) queue.addLast(target);
            }
        }
        Map<String, Integer> result = new HashMap<>();
        for (GraphLayoutNode node : request.nodes()) result.put(node.id(), node.preferredLayer() >= 0
                ? node.preferredLayer() : componentLayer.getOrDefault(component.get(node.id()), 0));
        return Map.copyOf(result);
    }

    private static void minimizeCrossings(Map<Integer, List<GraphLayoutNode>> layers, List<GraphLayoutEdge> edges) {
        Map<String, Set<String>> neighbors = undirectedNeighbors(edges);
        List<Integer> keys = new ArrayList<>(layers.keySet());
        int nodeCount = layers.values().stream().mapToInt(List::size).sum();
        int sweeps = nodeCount > 500 ? 4 : nodeCount > 200 ? 6 : 10;
        for (int sweep = 0; sweep < sweeps; sweep++) {
            checkInterrupted();
            if ((sweep & 1) == 1) Collections.reverse(keys);
            Map<String, Integer> rank = ranks(layers);
            for (int key : keys) layers.get(key).sort(Comparator
                    .comparingInt(GraphLayoutNode::semanticLane)
                    .thenComparingDouble(node -> barycenter(node.id(), neighbors, rank))
                    .thenComparing(GraphLayoutNode::id));
            if ((sweep & 1) == 1) Collections.reverse(keys);
        }
    }

    private static Map<String, ForceDirectedGraphLayoutPolicy.Position> coordinates(
            Map<Integer, List<GraphLayoutNode>> layers, GraphLayoutRequest request, int targetRows) {
        int[] maxRows = new int[3];
        double maxHeight = request.nodes().stream().mapToDouble(GraphLayoutNode::height).max().orElse(120.0);
        Map<String, Integer> degree = degrees(request.edges());
        int maximumDegree = degree.values().stream().mapToInt(Integer::intValue).max().orElse(0);
        for (List<GraphLayoutNode> layer : layers.values()) for (int lane = -1; lane <= 1; lane++) {
            int currentLane = lane;
            int count = (int) layer.stream().filter(node -> node.semanticLane() == currentLane).count();
            maxRows[lane + 1] = Math.max(maxRows[lane + 1], Math.min(targetRows, count));
        }
        double pitchY = maxHeight + request.verticalGap() + Math.min(100.0, maximumDegree * 5.0);
        double[] laneY = {MARGIN, MARGIN + maxRows[0] * pitchY + request.verticalGap(), 0.0};
        laneY[2] = laneY[1] + maxRows[1] * pitchY + request.verticalGap();
        Map<String, ForceDirectedGraphLayoutPolicy.Position> result = new LinkedHashMap<>();
        double x = MARGIN;
        for (List<GraphLayoutNode> layer : layers.values()) {
            double maxWidth = layer.stream().mapToDouble(GraphLayoutNode::width).max().orElse(180.0);
            int widestColumns = 1;
            for (int lane = -1; lane <= 1; lane++) {
                int currentLane = lane;
                List<GraphLayoutNode> laneNodes = layer.stream()
                        .filter(node -> node.semanticLane() == currentLane).toList();
                widestColumns = Math.max(widestColumns, (int) Math.ceil(laneNodes.size() / (double) targetRows));
                for (int index = 0; index < laneNodes.size(); index++) {
                    GraphLayoutNode node = laneNodes.get(index);
                    int column = index / targetRows, row = index % targetRows;
                    result.put(node.id(), new ForceDirectedGraphLayoutPolicy.Position(
                            x + column * (maxWidth + request.horizontalGap()), laneY[lane + 1] + row * pitchY));
                }
            }
            x += widestColumns * maxWidth + widestColumns * request.horizontalGap();
        }
        return Map.copyOf(result);
    }

    private static Map<String, ForceDirectedGraphLayoutPolicy.Position> organic(GraphLayoutRequest request) {
        List<GraphLayoutNode> nodes = request.nodes().stream().sorted(Comparator.comparing(GraphLayoutNode::id)).toList();
        int count = nodes.size();
        double ideal = Math.max(260.0, nodes.stream().mapToDouble(node -> Math.max(node.width(), node.height())).average().orElse(160.0) + request.verticalGap());
        double radius = Math.max(ideal, ideal * count / (2.0 * Math.PI));
        double[] x = new double[count], y = new double[count];
        Map<String, Integer> indexes = new HashMap<>();
        for (int i = 0; i < count; i++) {
            double angle = -Math.PI / 2.0 + 2.0 * Math.PI * i / Math.max(1, count);
            x[i] = radius + Math.cos(angle) * radius; y[i] = radius + Math.sin(angle) * radius; indexes.put(nodes.get(i).id(), i);
        }
        int iterations = count > 500 ? 36 : count > 200 ? 60 : 100;
        for (int iteration = 0; iteration < iterations; iteration++) {
            checkInterrupted();
            organicStep(request, nodes, indexes, x, y, ideal, iteration, iterations);
        }
        removeOverlaps(nodes, x, y, request.horizontalGap() * 0.35, request.verticalGap() * 0.35);
        Map<String, ForceDirectedGraphLayoutPolicy.Position> result = new LinkedHashMap<>();
        for (int i = 0; i < count; i++) result.put(nodes.get(i).id(), new ForceDirectedGraphLayoutPolicy.Position(x[i], y[i]));
        return Map.copyOf(result);
    }

    private static void organicStep(GraphLayoutRequest request, List<GraphLayoutNode> nodes, Map<String, Integer> indexes,
                                    double[] x, double[] y, double ideal, int iteration, int iterations) {
        int count = nodes.size(); double[] dx = new double[count], dy = new double[count];
        for (int a = 0; a < count; a++) for (int b = a + 1; b < count; b++) {
            double vx = x[a] - x[b], vy = y[a] - y[b], distance = Math.max(1.0, Math.hypot(vx, vy));
            double force = ideal * ideal / distance; double fx = vx / distance * force, fy = vy / distance * force;
            dx[a] += fx; dy[a] += fy; dx[b] -= fx; dy[b] -= fy;
        }
        for (GraphLayoutEdge edge : request.edges()) {
            Integer a = indexes.get(edge.sourceId()), b = indexes.get(edge.targetId()); if (a == null || b == null || a.equals(b)) continue;
            double vx = x[a] - x[b], vy = y[a] - y[b], distance = Math.max(1.0, Math.hypot(vx, vy));
            double force = distance * distance / ideal * edge.weight(); double fx = vx / distance * force, fy = vy / distance * force;
            dx[a] -= fx; dy[a] -= fy; dx[b] += fx; dy[b] += fy;
        }
        double temperature = Math.max(2.0, ideal * 0.55 * (1.0 - iteration / (double) iterations));
        for (int i = 0; i < count; i++) {
            double length = Math.max(0.001, Math.hypot(dx[i], dy[i]));
            x[i] += dx[i] / length * Math.min(length, temperature); y[i] += dy[i] / length * Math.min(length, temperature);
        }
    }

    private static void removeOverlaps(List<GraphLayoutNode> nodes, double[] x, double[] y, double gapX, double gapY) {
        for (int pass = 0; pass < 60; pass++) for (int a = 0; a < nodes.size(); a++) for (int b = a + 1; b < nodes.size(); b++) {
            double overlapX = Math.min(x[a] + nodes.get(a).width() + gapX, x[b] + nodes.get(b).width() + gapX) - Math.max(x[a], x[b]);
            double overlapY = Math.min(y[a] + nodes.get(a).height() + gapY, y[b] + nodes.get(b).height() + gapY) - Math.max(y[a], y[b]);
            if (overlapX <= 0.0 || overlapY <= 0.0) continue;
            if (overlapX < overlapY) { double shift = overlapX / 2.0 + 1.0; x[a] -= shift; x[b] += shift; }
            else { double shift = overlapY / 2.0 + 1.0; y[a] -= shift; y[b] += shift; }
        }
    }

    private static List<Set<String>> weakComponents(GraphLayoutRequest request) {
        Map<String, Set<String>> neighbors = undirectedNeighbors(request.edges());
        request.nodes().forEach(node -> neighbors.putIfAbsent(node.id(), new TreeSet<>()));
        Set<String> remaining = new TreeSet<>(neighbors.keySet()); List<Set<String>> result = new ArrayList<>();
        while (!remaining.isEmpty()) {
            String start = remaining.iterator().next(); Set<String> component = new TreeSet<>(); ArrayDeque<String> queue = new ArrayDeque<>(); queue.add(start); remaining.remove(start);
            while (!queue.isEmpty()) { String id = queue.removeFirst(); component.add(id); for (String next : neighbors.getOrDefault(id, Set.of())) if (remaining.remove(next)) queue.addLast(next); }
            result.add(Set.copyOf(component));
        }
        return List.copyOf(result);
    }

    private static Map<String, Set<String>> undirectedNeighbors(List<GraphLayoutEdge> edges) {
        Map<String, Set<String>> result = new TreeMap<>();
        for (GraphLayoutEdge edge : edges) { result.computeIfAbsent(edge.sourceId(), ignored -> new TreeSet<>()).add(edge.targetId()); result.computeIfAbsent(edge.targetId(), ignored -> new TreeSet<>()).add(edge.sourceId()); }
        return result;
    }

    private static Map<String, Integer> degrees(List<GraphLayoutEdge> edges) {
        Map<String, Integer> result = new HashMap<>();
        for (GraphLayoutEdge edge : edges) {
            result.merge(edge.sourceId(), 1, Integer::sum);
            result.merge(edge.targetId(), 1, Integer::sum);
        }
        return result;
    }

    private static Map<String, Integer> ranks(Map<Integer, List<GraphLayoutNode>> layers) {
        Map<String, Integer> result = new HashMap<>();
        layers.values().forEach(list -> { for (int i = 0; i < list.size(); i++) result.put(list.get(i).id(), i); });
        return result;
    }

    private static double barycenter(String id, Map<String, Set<String>> neighbors, Map<String, Integer> rank) {
        return neighbors.getOrDefault(id, Set.of()).stream().filter(rank::containsKey).mapToInt(rank::get).average().orElse(rank.getOrDefault(id, 0));
    }

    private static Map<String, GraphLayoutNode> nodesById(List<GraphLayoutNode> nodes) {
        Map<String, GraphLayoutNode> result = new HashMap<>(); nodes.forEach(node -> result.put(node.id(), node)); return result;
    }

    private static void checkInterrupted() {
        if (Thread.currentThread().isInterrupted()) {
            throw new java.util.concurrent.CancellationException("Cálculo de layout cancelado.");
        }
    }

    private static GraphLayoutRequest subset(GraphLayoutRequest request, Set<String> ids) {
        return new GraphLayoutRequest(request.nodes().stream().filter(node -> ids.contains(node.id())).toList(),
                request.edges().stream().filter(edge -> ids.contains(edge.sourceId()) && ids.contains(edge.targetId())).toList(),
                request.mode(), request.horizontalGap(), request.verticalGap(), request.targetRows());
    }

    private static ComponentPlacement normalizedPlacement(List<GraphLayoutNode> nodes,
            Map<String, ForceDirectedGraphLayoutPolicy.Position> positions) {
        double minX = Double.POSITIVE_INFINITY, minY = Double.POSITIVE_INFINITY, maxX = 0.0, maxY = 0.0;
        Map<String, GraphLayoutNode> byId = nodesById(nodes);
        for (var entry : positions.entrySet()) { GraphLayoutNode node = byId.get(entry.getKey()); if (node == null) continue;
            minX = Math.min(minX, entry.getValue().x()); minY = Math.min(minY, entry.getValue().y()); maxX = Math.max(maxX, entry.getValue().x() + node.width()); maxY = Math.max(maxY, entry.getValue().y() + node.height()); }
        if (!Double.isFinite(minX)) return new ComponentPlacement(Map.of(), 1.0, 1.0);
        Map<String, ForceDirectedGraphLayoutPolicy.Position> normalized = new LinkedHashMap<>();
        for (var entry : positions.entrySet()) normalized.put(entry.getKey(), new ForceDirectedGraphLayoutPolicy.Position(entry.getValue().x() - minX, entry.getValue().y() - minY));
        return new ComponentPlacement(Map.copyOf(normalized), Math.max(1.0, maxX - minX), Math.max(1.0, maxY - minY));
    }

    private record ComponentPlacement(Map<String, ForceDirectedGraphLayoutPolicy.Position> positions,
                                      double width, double height) { }
}
