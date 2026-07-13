package com.marcosmoreira.domainmodelstudio.presentation.interactivecanvas;

import java.util.Comparator;
import java.util.LinkedHashSet;
import java.util.List;
import java.util.Map;
import java.util.Objects;
import java.util.Optional;
import java.util.Set;

/**
 * Selecciona una ventana materializable del snapshot completo sin filtrar el modelo.
 *
 * <p>La prioridad es geométrica: primero elementos dentro del viewport, luego el margen de
 * precarga y, dentro de cada banda, la menor distancia al centro visible. El resultado es
 * determinista para que pan/zoom no produzca parpadeos por órdenes inestables.</p>
 */
public final class CanvasViewportVirtualizationPlanner {

    private final CanvasConnectorRouteCache routeCache = new CanvasConnectorRouteCache();

    public CanvasVirtualizationPlan plan(
            InteractiveCanvasModel model,
            CanvasBounds viewportBounds,
            double zoomFactor,
            CanvasVirtualizationSettings settings
    ) {
        Objects.requireNonNull(model, "model");
        Objects.requireNonNull(viewportBounds, "viewportBounds");
        Objects.requireNonNull(settings, "settings");
        CanvasBounds preload = viewportBounds.expandedBy(settings.effectivePreloadMargin(zoomFactor));
        CanvasVirtualizationLevelOfDetail level = settings.levelForZoom(zoomFactor);

        List<InteractiveCanvasNode> visibleNodes = model.visibleNodes();
        List<InteractiveCanvasConnector> visibleConnectors = model.visibleConnectors();
        routeCache.retainConnectorIds(idsOfConnectors(visibleConnectors));
        if (!settings.shouldVirtualize(visibleNodes.size(), visibleConnectors.size())) {
            return new CanvasVirtualizationPlan(
                    visibleNodes,
                    visibleConnectors,
                    idsOfNodes(visibleNodes),
                    idsOfConnectors(visibleConnectors),
                    viewportBounds,
                    preload,
                    level,
                    visibleNodes.size(),
                    visibleConnectors.size());
        }

        Set<String> priorityConnectorIds = model.selection().selectedConnectorIds();
        Set<String> priorityNodeIds = priorityNodeIds(model, visibleConnectors, priorityConnectorIds);
        CanvasSpatialIndex<InteractiveCanvasNode> nodeIndex = CanvasSpatialIndex.build(visibleNodes.stream()
                .flatMap(node -> model.layoutForNode(node.id()).stream()
                        .map(layout -> new CanvasSpatialIndex.Entry<>(node, CanvasBounds.from(layout))))
                .toList());
        List<InteractiveCanvasNode> orderedNodes = nodeIndex.query(preload).stream()
                .sorted(nodeComparator(model, viewportBounds, priorityNodeIds))
                .limit(settings.nodeLimit(zoomFactor))
                .toList();
        Set<String> materializedNodeIds = idsOfNodes(orderedNodes);
        Map<String, CanvasBounds> connectorBounds = visibleConnectors.stream()
                .flatMap(connector -> Optional.ofNullable(routeCache.bounds(connector, model)).stream()
                        .map(bounds -> Map.entry(connector.id(), bounds)))
                .collect(java.util.stream.Collectors.toUnmodifiableMap(Map.Entry::getKey, Map.Entry::getValue));

        List<InteractiveCanvasConnector> orderedConnectors = visibleConnectors.stream()
                .filter(connector -> connectorMaterializable(
                        connector, connectorBounds.get(connector.id()), materializedNodeIds, preload))
                .sorted(connectorComparator(connectorBounds, viewportBounds, priorityConnectorIds))
                .limit(settings.connectorLimit(zoomFactor))
                .toList();

        return new CanvasVirtualizationPlan(
                orderedNodes,
                orderedConnectors,
                materializedNodeIds,
                idsOfConnectors(orderedConnectors),
                viewportBounds,
                preload,
                level,
                visibleNodes.size(),
                visibleConnectors.size());
    }

    private static Comparator<InteractiveCanvasNode> nodeComparator(
            InteractiveCanvasModel model,
            CanvasBounds viewport,
            Set<String> priorityNodeIds
    ) {
        return Comparator
                .comparingInt((InteractiveCanvasNode node) -> priorityNodeIds.contains(node.id()) ? -1 : 0)
                .thenComparingInt(node -> model.layoutForNode(node.id())
                        .map(CanvasBounds::from)
                        .map(bounds -> bounds.intersects(viewport) ? 0 : 1)
                        .orElse(2))
                .thenComparingDouble(node -> model.layoutForNode(node.id())
                        .map(CanvasBounds::from)
                        .map(bounds -> distanceSquared(bounds.centerX(), bounds.centerY(), viewport.centerX(), viewport.centerY()))
                        .orElse(Double.POSITIVE_INFINITY))
                .thenComparing(InteractiveCanvasNode::id);
    }

    private static Comparator<InteractiveCanvasConnector> connectorComparator(
            Map<String, CanvasBounds> connectorBounds,
            CanvasBounds viewport,
            Set<String> priorityConnectorIds
    ) {
        return Comparator
                .comparingInt((InteractiveCanvasConnector connector) -> priorityConnectorIds.contains(connector.id()) ? -1 : 0)
                .thenComparingInt(connector -> intersectsViewport(connectorBounds.get(connector.id()), viewport))
                .thenComparingDouble(connector -> distanceToViewport(
                        connectorBounds.get(connector.id()), viewport))
                .thenComparing(InteractiveCanvasConnector::id);
    }

    private static Set<String> priorityNodeIds(
            InteractiveCanvasModel model,
            List<InteractiveCanvasConnector> connectors,
            Set<String> priorityConnectorIds
    ) {
        Set<String> ids = new LinkedHashSet<>(model.selection().selectedNodeIds());
        for (InteractiveCanvasConnector connector : connectors) {
            if (priorityConnectorIds.contains(connector.id())) {
                ids.add(connector.sourceNodeId());
                ids.add(connector.targetNodeId());
            }
        }
        return Set.copyOf(ids);
    }

    private static boolean connectorMaterializable(
            InteractiveCanvasConnector connector,
            CanvasBounds connectorBounds,
            Set<String> materializedNodeIds,
            CanvasBounds preload
    ) {
        if (materializedNodeIds.contains(connector.sourceNodeId())
                && materializedNodeIds.contains(connector.targetNodeId())) {
            return true;
        }
        return connectorBounds != null && connectorBounds.intersects(preload);
    }

    CanvasConnectorRouteCache routeCache() { return routeCache; }

    private static Set<String> idsOfNodes(List<InteractiveCanvasNode> nodes) {
        Set<String> ids = new LinkedHashSet<>();
        for (InteractiveCanvasNode node : nodes) {
            ids.add(node.id());
        }
        return Set.copyOf(ids);
    }

    private static Set<String> idsOfConnectors(List<InteractiveCanvasConnector> connectors) {
        Set<String> ids = new LinkedHashSet<>();
        for (InteractiveCanvasConnector connector : connectors) {
            ids.add(connector.id());
        }
        return Set.copyOf(ids);
    }

    private static double distanceSquared(double x1, double y1, double x2, double y2) {
        double dx = x1 - x2;
        double dy = y1 - y2;
        return dx * dx + dy * dy;
    }

    private static int intersectsViewport(CanvasBounds bounds, CanvasBounds viewport) {
        return bounds == null ? 2 : bounds.intersects(viewport) ? 0 : 1;
    }

    private static double distanceToViewport(CanvasBounds bounds, CanvasBounds viewport) {
        return bounds == null ? Double.POSITIVE_INFINITY : distanceSquared(
                bounds.centerX(), bounds.centerY(), viewport.centerX(), viewport.centerY());
    }
}
