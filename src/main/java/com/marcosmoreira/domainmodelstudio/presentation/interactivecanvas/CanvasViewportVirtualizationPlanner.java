package com.marcosmoreira.domainmodelstudio.presentation.interactivecanvas;

import com.marcosmoreira.domainmodelstudio.domain.layout.BendPoint;
import com.marcosmoreira.domainmodelstudio.domain.layout.ConnectorLayout;
import com.marcosmoreira.domainmodelstudio.domain.layout.NodeLayout;
import java.util.ArrayList;
import java.util.Comparator;
import java.util.LinkedHashSet;
import java.util.List;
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

        List<InteractiveCanvasNode> orderedNodes = visibleNodes.stream()
                .filter(node -> model.layoutForNode(node.id())
                        .map(CanvasBounds::from)
                        .filter(bounds -> bounds.intersects(preload))
                        .isPresent())
                .sorted(nodeComparator(model, viewportBounds))
                .limit(settings.nodeLimit(zoomFactor))
                .toList();
        Set<String> materializedNodeIds = idsOfNodes(orderedNodes);

        List<InteractiveCanvasConnector> orderedConnectors = visibleConnectors.stream()
                .filter(connector -> connectorMaterializable(connector, model, materializedNodeIds, preload))
                .sorted(connectorComparator(model, viewportBounds))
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
            CanvasBounds viewport
    ) {
        return Comparator
                .comparingInt((InteractiveCanvasNode node) -> model.layoutForNode(node.id())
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
            InteractiveCanvasModel model,
            CanvasBounds viewport
    ) {
        return Comparator
                .comparingInt((InteractiveCanvasConnector connector) -> routeBounds(connector, model)
                        .map(bounds -> bounds.intersects(viewport) ? 0 : 1)
                        .orElse(2))
                .thenComparingDouble(connector -> routeBounds(connector, model)
                        .map(bounds -> distanceSquared(bounds.centerX(), bounds.centerY(), viewport.centerX(), viewport.centerY()))
                        .orElse(Double.POSITIVE_INFINITY))
                .thenComparing(InteractiveCanvasConnector::id);
    }

    private static boolean connectorMaterializable(
            InteractiveCanvasConnector connector,
            InteractiveCanvasModel model,
            Set<String> materializedNodeIds,
            CanvasBounds preload
    ) {
        if (materializedNodeIds.contains(connector.sourceNodeId())
                && materializedNodeIds.contains(connector.targetNodeId())) {
            return true;
        }
        return routeBounds(connector, model).filter(bounds -> bounds.intersects(preload)).isPresent();
    }

    private static Optional<CanvasBounds> routeBounds(
            InteractiveCanvasConnector connector,
            InteractiveCanvasModel model
    ) {
        List<double[]> points = new ArrayList<>();
        model.layoutForNode(connector.sourceNodeId())
                .map(CanvasBounds::from)
                .ifPresent(bounds -> points.add(new double[]{bounds.centerX(), bounds.centerY()}));
        model.layoutForConnector(connector.id())
                .map(ConnectorLayout::bendPoints)
                .orElse(List.of())
                .forEach(point -> points.add(point(point)));
        model.layoutForNode(connector.targetNodeId())
                .map(CanvasBounds::from)
                .ifPresent(bounds -> points.add(new double[]{bounds.centerX(), bounds.centerY()}));
        if (points.isEmpty()) {
            return Optional.empty();
        }
        double minX = Double.POSITIVE_INFINITY;
        double minY = Double.POSITIVE_INFINITY;
        double maxX = Double.NEGATIVE_INFINITY;
        double maxY = Double.NEGATIVE_INFINITY;
        for (double[] point : points) {
            minX = Math.min(minX, point[0]);
            minY = Math.min(minY, point[1]);
            maxX = Math.max(maxX, point[0]);
            maxY = Math.max(maxY, point[1]);
        }
        return Optional.of(CanvasBounds.of(minX, minY, Math.max(1.0, maxX - minX), Math.max(1.0, maxY - minY)));
    }

    private static double[] point(BendPoint point) {
        return new double[]{point.x(), point.y()};
    }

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
}
