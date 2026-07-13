package com.marcosmoreira.domainmodelstudio.application.visual;

import com.marcosmoreira.domainmodelstudio.domain.freegraph.FreeGraphDocument;
import com.marcosmoreira.domainmodelstudio.domain.freegraph.FreeGraphNode;
import java.util.Comparator;
import java.util.List;
import java.util.LinkedHashMap;
import java.util.Map;
import java.util.Objects;
import java.util.Collections;
import java.util.WeakHashMap;

/** Política visual mínima para convertir nodos semánticos de Grafo libre en cajas ubicables. */
public final class FreeGraphLayoutPolicy {

    public static final double NODE_WIDTH = 184.0;
    public static final double NODE_HEIGHT = 118.0;

    private final VisualTextFitPolicy textFitPolicy = new VisualTextFitPolicy();
    private final SharedGraphLayoutEngine graphLayoutEngine = new SharedGraphLayoutEngine();
    private final Map<FreeGraphDocument, PreparedLayout> preparedLayouts =
            Collections.synchronizedMap(new WeakHashMap<>());

    public List<VisualNodeReference> visualReferences(FreeGraphDocument document, int startingIndex) {
        Objects.requireNonNull(document, "document");
        int base = Math.max(0, startingIndex);
        PreparedLayout prepared = preparedLayout(document);
        List<FreeGraphNode> orderedNodes = prepared.orderedNodes();
        Map<String, VisualTextFitPolicy.BoxSize> sizes = prepared.sizes();
        GraphLayoutResult layout = prepared.layout();
        java.util.ArrayList<VisualNodeReference> references = new java.util.ArrayList<>();
        for (int i = 0; i < orderedNodes.size(); i++) {
            FreeGraphNode node = orderedNodes.get(i);
            VisualTextFitPolicy.BoxSize size = sizes.get(node.id());
            var position = layout.positions().get(node.id());
            references.add(new VisualNodeReference(
                    VisualElementLayoutIds.freeGraphNode(node.id()),
                    size.width(),
                    size.height(),
                    base + i, -1, -1,
                    position == null ? Double.NaN : position.x(),
                    position == null ? Double.NaN : position.y()));
        }
        return List.copyOf(references);
    }

    private PreparedLayout preparedLayout(FreeGraphDocument document) {
        synchronized (preparedLayouts) {
            PreparedLayout cached = preparedLayouts.get(document);
            if (cached != null) {
                return cached;
            }
            List<FreeGraphNode> orderedNodes = document.nodes().stream()
                    .sorted(Comparator
                            .comparingInt(FreeGraphNode::orderIndex)
                            .thenComparing(FreeGraphNode::title)
                            .thenComparing(FreeGraphNode::id))
                    .toList();
            Map<String, VisualTextFitPolicy.BoxSize> sizes = new LinkedHashMap<>();
            for (FreeGraphNode node : orderedNodes) {
                sizes.put(node.id(), textFitPolicy.fitCard(
                        new VisualTextFitPolicy.BoxSize(NODE_WIDTH, NODE_HEIGHT),
                        node.title(), node.content()));
            }
            Map<String, VisualTextFitPolicy.BoxSize> immutableSizes = Map.copyOf(sizes);
            PreparedLayout prepared = new PreparedLayout(
                    List.copyOf(orderedNodes),
                    immutableSizes,
                    graphLayoutEngine.layout(layoutRequest(document, orderedNodes, immutableSizes)));
            preparedLayouts.put(document, prepared);
            return prepared;
        }
    }

    private record PreparedLayout(
            List<FreeGraphNode> orderedNodes,
            Map<String, VisualTextFitPolicy.BoxSize> sizes,
            GraphLayoutResult layout
    ) { }

    private static GraphLayoutRequest layoutRequest(
            FreeGraphDocument document,
            List<FreeGraphNode> nodes,
            Map<String, VisualTextFitPolicy.BoxSize> sizes
    ) {
        List<GraphLayoutNode> graphNodes = nodes.stream().map(node -> {
            VisualTextFitPolicy.BoxSize size = sizes.get(node.id());
            return GraphLayoutNode.automatic(node.id(), size.width(), size.height());
        }).toList();
        List<GraphLayoutEdge> graphEdges = document.edges().stream().map(edge -> new GraphLayoutEdge(
                edge.id(), edge.sourceNodeId(), edge.targetNodeId(), 1.0,
                edge.direction() == com.marcosmoreira.domainmodelstudio.domain.freegraph.FreeGraphEdgeDirection.DIRECTED)).toList();
        long directed = graphEdges.stream().filter(GraphLayoutEdge::directed).count();
        GraphLayoutRequest.Mode mode = document.graphKind() == com.marcosmoreira.domainmodelstudio.domain.freegraph.FreeGraphKind.UNDIRECTED
                || directed * 2 < Math.max(1, graphEdges.size())
                ? GraphLayoutRequest.Mode.ORGANIC : GraphLayoutRequest.Mode.HIERARCHICAL;
        int targetRows = Math.max(5, (int) Math.ceil(Math.sqrt(Math.max(1, nodes.size()))));
        return new GraphLayoutRequest(graphNodes, graphEdges, mode, 170.0, 120.0, targetRows);
    }
}
