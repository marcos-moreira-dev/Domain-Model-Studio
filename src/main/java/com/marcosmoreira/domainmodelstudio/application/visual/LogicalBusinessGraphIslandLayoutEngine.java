package com.marcosmoreira.domainmodelstudio.application.visual;

import com.marcosmoreira.domainmodelstudio.domain.logicalbusinessgraph.LogicalBusinessGraphDocument;
import java.util.*;

/** Organiza cada comunidad lógica localmente y empaqueta las comunidades como islas. */
final class LogicalBusinessGraphIslandLayoutEngine {
    private static final double OUTER_MARGIN = 90.0;
    private static final double ISLAND_PADDING = 42.0;
    private static final double ISLAND_GAP_X = 190.0;
    private static final double ISLAND_GAP_Y = 210.0;
    private final LogicalBusinessGraphIslandPartitioner partitioner = new LogicalBusinessGraphIslandPartitioner();
    private final SharedGraphLayoutEngine sharedEngine = new SharedGraphLayoutEngine();
    private final GraphLayoutQualityEvaluator evaluator = new GraphLayoutQualityEvaluator();

    GraphLayoutResult layout(LogicalBusinessGraphDocument document, GraphLayoutRequest request) {
        Objects.requireNonNull(document, "document");
        Objects.requireNonNull(request, "request");
        List<LogicalBusinessGraphIslandPartitioner.Island> islands = partitioner.partition(document);
        if (islands.size() <= 1) return sharedEngine.layout(request);
        Map<String, GraphLayoutNode> nodesById = new HashMap<>();
        request.nodes().forEach(node -> nodesById.put(node.id(), node));
        List<Placement> placements = new ArrayList<>();
        for (int index = 0; index < islands.size(); index++) {
            checkInterrupted();
            VisualLayoutProgress.report("Organizando isla funcional " + (index + 1) + " de " + islands.size() + "…",
                    0.10 + 0.52 * index / Math.max(1.0, islands.size()));
            var island = islands.get(index);
            Set<String> ids = island.nodeIds().stream().filter(nodesById::containsKey)
                    .collect(java.util.stream.Collectors.toCollection(TreeSet::new));
            if (ids.isEmpty()) continue;
            GraphLayoutRequest localRequest = subset(request, ids);
            GraphLayoutResult local = sharedEngine.layoutWithoutProgress(localRequest);
            placements.add(normalize(island.id(), localRequest.nodes(), local.positions()));
        }
        VisualLayoutProgress.report("Empaquetando islas funcionales…", 0.68);
        Map<String, ForceDirectedGraphLayoutPolicy.Position> packed = pack(placements);
        VisualLayoutProgress.report("Evaluando distribución por islas…", 0.72);
        return evaluator.evaluate(request, packed);
    }

    private static GraphLayoutRequest subset(GraphLayoutRequest request, Set<String> ids) {
        List<GraphLayoutNode> nodes = request.nodes().stream().filter(node -> ids.contains(node.id())).toList();
        List<GraphLayoutEdge> edges = request.edges().stream()
                .filter(edge -> ids.contains(edge.sourceId()) && ids.contains(edge.targetId())).toList();
        int targetRows = Math.max(3, (int) Math.ceil(Math.sqrt(Math.max(1, nodes.size()))));
        return new GraphLayoutRequest(nodes, edges, GraphLayoutRequest.Mode.HIERARCHICAL,
                Math.min(155.0, request.horizontalGap()), Math.min(94.0, request.verticalGap()), targetRows);
    }

    private static Placement normalize(
            String id, List<GraphLayoutNode> nodes,
            Map<String, ForceDirectedGraphLayoutPolicy.Position> positions) {
        Map<String, GraphLayoutNode> sizes = new HashMap<>();
        nodes.forEach(node -> sizes.put(node.id(), node));
        double minX = Double.MAX_VALUE, minY = Double.MAX_VALUE;
        double maxX = -Double.MAX_VALUE, maxY = -Double.MAX_VALUE;
        for (var entry : positions.entrySet()) {
            GraphLayoutNode node = sizes.get(entry.getKey());
            if (node == null) continue;
            minX = Math.min(minX, entry.getValue().x()); minY = Math.min(minY, entry.getValue().y());
            maxX = Math.max(maxX, entry.getValue().x() + node.width());
            maxY = Math.max(maxY, entry.getValue().y() + node.height());
        }
        if (!Double.isFinite(minX)) return new Placement(id, Map.of(), 0.0, 0.0);
        Map<String, ForceDirectedGraphLayoutPolicy.Position> normalized = new LinkedHashMap<>();
        for (var entry : positions.entrySet()) normalized.put(entry.getKey(), new ForceDirectedGraphLayoutPolicy.Position(
                entry.getValue().x() - minX + ISLAND_PADDING,
                entry.getValue().y() - minY + ISLAND_PADDING));
        return new Placement(id, Map.copyOf(normalized),
                maxX - minX + ISLAND_PADDING * 2.0, maxY - minY + ISLAND_PADDING * 2.0);
    }

    private static Map<String, ForceDirectedGraphLayoutPolicy.Position> pack(List<Placement> placements) {
        double area = placements.stream().mapToDouble(item -> item.width() * item.height()).sum();
        double widest = placements.stream().mapToDouble(Placement::width).max().orElse(1_400.0);
        double targetWidth = Math.max(widest + OUTER_MARGIN * 2.0, Math.sqrt(Math.max(1.0, area)) * 1.48);
        Map<String, ForceDirectedGraphLayoutPolicy.Position> result = new LinkedHashMap<>();
        double x = OUTER_MARGIN, y = OUTER_MARGIN, rowHeight = 0.0;
        for (Placement placement : placements) {
            if (x > OUTER_MARGIN && x + placement.width() > targetWidth) {
                x = OUTER_MARGIN; y += rowHeight + ISLAND_GAP_Y; rowHeight = 0.0;
            }
            for (var entry : placement.positions().entrySet()) result.put(entry.getKey(),
                    new ForceDirectedGraphLayoutPolicy.Position(x + entry.getValue().x(), y + entry.getValue().y()));
            x += placement.width() + ISLAND_GAP_X;
            rowHeight = Math.max(rowHeight, placement.height());
        }
        return Map.copyOf(result);
    }

    private static void checkInterrupted() {
        if (Thread.currentThread().isInterrupted()) throw new java.util.concurrent.CancellationException("Layout cancelado");
    }

    private record Placement(String id, Map<String, ForceDirectedGraphLayoutPolicy.Position> positions,
                             double width, double height) { }
}
