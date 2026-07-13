package com.marcosmoreira.domainmodelstudio.application.visual;

import com.marcosmoreira.domainmodelstudio.domain.logicalbusinessgraph.LogicalBusinessGraphDocument;
import com.marcosmoreira.domainmodelstudio.domain.logicalbusinessgraph.LogicalBusinessGraphNode;
import java.util.*;

/** Política visual para ubicar tarjetas semánticas del Grafo lógico del negocio. */
public final class LogicalBusinessGraphLayoutPolicy {

    public static final double NODE_WIDTH = 226.0;
    public static final double NODE_HEIGHT = 124.0;

    private final VisualTextFitPolicy textFitPolicy = new VisualTextFitPolicy();
    // Cada isla delega su distribución local al SharedGraphLayoutEngine transversal.
    private final LogicalBusinessGraphIslandLayoutEngine islandLayoutEngine = new LogicalBusinessGraphIslandLayoutEngine();
    private final Map<LogicalBusinessGraphDocument, PreparedLayout> preparedLayouts =
            Collections.synchronizedMap(new WeakHashMap<>());

    public List<VisualNodeReference> visualReferences(LogicalBusinessGraphDocument document, int startingIndex) {
        Objects.requireNonNull(document, "document");
        int base = Math.max(0, startingIndex);
        PreparedLayout prepared = preparedLayout(document);
        List<LogicalBusinessGraphNode> orderedNodes = prepared.orderedNodes();
        Map<String, VisualTextFitPolicy.BoxSize> sizes = prepared.sizes();
        GraphLayoutResult layout = prepared.layout();
        java.util.ArrayList<VisualNodeReference> references = new java.util.ArrayList<>();
        for (int i = 0; i < orderedNodes.size(); i++) {
            LogicalBusinessGraphNode node = orderedNodes.get(i);
            VisualTextFitPolicy.BoxSize size = sizes.get(node.code());
            ForceDirectedGraphLayoutPolicy.Position position = layout.positions().get(node.code());
            references.add(new VisualNodeReference(
                    VisualElementLayoutIds.logicalBusinessGraphNode(node.code()),
                    size.width(),
                    size.height(),
                    base + i, -1, -1,
                    position == null ? Double.NaN : position.x(),
                    position == null ? Double.NaN : position.y()));
        }
        return List.copyOf(references);
    }

    private PreparedLayout preparedLayout(LogicalBusinessGraphDocument document) {
        synchronized (preparedLayouts) {
            PreparedLayout cached = preparedLayouts.get(document);
            if (cached != null) {
                return cached;
            }
            List<LogicalBusinessGraphNode> orderedNodes = crossingAwareOrder(document);
            Map<String, VisualTextFitPolicy.BoxSize> sizes = new LinkedHashMap<>();
            for (LogicalBusinessGraphNode node : orderedNodes) {
                sizes.put(node.code(), textFitPolicy.fitLargeCard(
                        new VisualTextFitPolicy.BoxSize(NODE_WIDTH, NODE_HEIGHT),
                        node.title(), node.description()));
            }
            Map<String, VisualTextFitPolicy.BoxSize> immutableSizes = Map.copyOf(sizes);
            PreparedLayout prepared = new PreparedLayout(
                    List.copyOf(orderedNodes),
                    immutableSizes,
                    islandLayoutEngine.layout(document, layoutRequest(document, orderedNodes, immutableSizes)));
            preparedLayouts.put(document, prepared);
            return prepared;
        }
    }

    private record PreparedLayout(
            List<LogicalBusinessGraphNode> orderedNodes,
            Map<String, VisualTextFitPolicy.BoxSize> sizes,
            GraphLayoutResult layout
    ) { }

    private static GraphLayoutRequest layoutRequest(
            LogicalBusinessGraphDocument document,
            List<LogicalBusinessGraphNode> nodes,
            Map<String, VisualTextFitPolicy.BoxSize> sizes
    ) {
        List<GraphLayoutNode> graphNodes = nodes.stream().map(node -> {
            VisualTextFitPolicy.BoxSize size = sizes.get(node.code());
            return new GraphLayoutNode(node.code(), size.width(), size.height(),
                    preferredLayer(document, node), semanticLane(node.kind()));
        }).toList();
        List<GraphLayoutEdge> graphEdges = document.edges().stream().map(edge -> new GraphLayoutEdge(
                edge.id(), edge.sourceCode(), edge.targetCode(), relationWeight(edge.relationKind()), true)).toList();
        int targetRows = Math.max(5, (int) Math.ceil(Math.sqrt(Math.max(1, nodes.size()) * 0.85)));
        return new GraphLayoutRequest(graphNodes, graphEdges, GraphLayoutRequest.Mode.HIERARCHICAL,
                190.0, 116.0, targetRows);
    }

    private static int preferredLayer(LogicalBusinessGraphDocument document, LogicalBusinessGraphNode node) {
        int primary = primaryLayer(node.kind());
        if (primary >= 0) return primary;
        return (int) Math.round(document.edges().stream()
                .filter(edge -> edge.sourceCode().equals(node.code()) || edge.targetCode().equals(node.code()))
                .map(edge -> edge.sourceCode().equals(node.code()) ? edge.targetCode() : edge.sourceCode())
                .flatMap(code -> document.nodes().stream().filter(candidate -> candidate.code().equals(code)))
                .filter(candidate -> primaryLayer(candidate.kind()) >= 0)
                .mapToInt(candidate -> primaryLayer(candidate.kind()))
                .average().orElse(3.0));
    }

    private static int primaryLayer(com.marcosmoreira.domainmodelstudio.domain.logicalbusinessgraph.LogicalBusinessGraphNodeKind kind) {
        return switch (kind) {
            case MACRO_FLOW -> 0;
            case FLOW -> 1;
            case USE_CASE -> 2;
            case ACTION -> 3;
            default -> -1;
        };
    }

    private static int semanticLane(com.marcosmoreira.domainmodelstudio.domain.logicalbusinessgraph.LogicalBusinessGraphNodeKind kind) {
        return switch (kind) {
            case BUSINESS_RULE, PRECONDITION, INVARIANT, RISK, PENDING_QUESTION -> -1;
            case ENTITY, STATE, REPORT, POSTCONDITION -> 1;
            default -> 0;
        };
    }

    private static double relationWeight(com.marcosmoreira.domainmodelstudio.domain.logicalbusinessgraph.LogicalBusinessGraphRelationKind kind) {
        return switch (kind) {
            case CONTAINS, USES, EXECUTES -> 2.4;
            case REQUIRES, APPLIES, PROTECTS, GUARANTEES, CREATES, MODIFIES, CONSULTS, GENERATES -> 1.6;
            default -> 1.0;
        };
    }

    private static List<LogicalBusinessGraphNode> crossingAwareOrder(LogicalBusinessGraphDocument document) {
        Map<Integer, List<LogicalBusinessGraphNode>> layers = new TreeMap<>();
        document.nodes().stream().sorted(Comparator.comparing(LogicalBusinessGraphNode::code))
                .forEach(node -> layers.computeIfAbsent(node.kind().ordinal(), ignored -> new ArrayList<>()).add(node));
        Map<String, Double> rank = new HashMap<>();
        layers.forEach((layer, nodes) -> {
            for (int index = 0; index < nodes.size(); index++) rank.put(nodes.get(index).code(), layer * 10_000.0 + index);
        });
        for (Map.Entry<Integer, List<LogicalBusinessGraphNode>> entry : layers.entrySet()) {
            List<LogicalBusinessGraphNode> nodes = entry.getValue();
            nodes.sort(Comparator
                    .comparingDouble((LogicalBusinessGraphNode node) -> incomingBarycenter(document, node.code(), rank))
                    .thenComparing(LogicalBusinessGraphNode::code));
            for (int index = 0; index < nodes.size(); index++) rank.put(nodes.get(index).code(), entry.getKey() * 10_000.0 + index);
        }
        return layers.values().stream().flatMap(List::stream).toList();
    }

    private static double incomingBarycenter(LogicalBusinessGraphDocument document, String targetCode,
                                             Map<String, Double> rank) {
        return document.edges().stream().filter(edge -> edge.targetCode().equals(targetCode))
                .mapToDouble(edge -> rank.getOrDefault(edge.sourceCode(), Double.MAX_VALUE / 4.0))
                .average().orElse(rank.getOrDefault(targetCode, Double.MAX_VALUE / 4.0));
    }
}
