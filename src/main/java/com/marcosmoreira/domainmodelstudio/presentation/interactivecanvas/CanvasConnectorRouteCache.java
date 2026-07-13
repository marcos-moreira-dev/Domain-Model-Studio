package com.marcosmoreira.domainmodelstudio.presentation.interactivecanvas;

import com.marcosmoreira.domainmodelstudio.domain.layout.NodeLayout;
import com.marcosmoreira.domainmodelstudio.presentation.drawing.DiagramDrawingFacade;
import java.util.LinkedHashMap;
import java.util.List;
import java.util.Map;
import java.util.Set;
import javafx.geometry.Point2D;

/** Conserva rutas inmutables mientras sus extremos y bendpoints no cambien. */
final class CanvasConnectorRouteCache {

    private static final int MAX_ENTRIES = 12_000;
    private final Map<String, CachedRoute> entries = new LinkedHashMap<>(256, 0.75f, true) {
        @Override protected boolean removeEldestEntry(Map.Entry<String, CachedRoute> eldest) {
            return size() > MAX_ENTRIES;
        }
    };

    synchronized List<Point2D> route(InteractiveCanvasConnector connector, InteractiveCanvasModel model) {
        NodeLayout source = model.layoutForNode(connector.sourceNodeId()).orElse(null);
        NodeLayout target = model.layoutForNode(connector.targetNodeId()).orElse(null);
        if (source == null || target == null) return List.of();
        Fingerprint fingerprint = fingerprint(source, target, model, connector.id());
        CachedRoute cached = entries.get(connector.id());
        if (cached != null && cached.fingerprint().equals(fingerprint)) return cached.route();
        List<Point2D> route = List.copyOf(CanvasConnectorGeometry.edgeToEdgePoints(
                source, target, model.layoutForConnector(connector.id()), DiagramDrawingFacade.defaults()));
        entries.put(connector.id(), new CachedRoute(fingerprint, route, bounds(route)));
        return route;
    }

    synchronized CanvasBounds bounds(InteractiveCanvasConnector connector, InteractiveCanvasModel model) {
        List<Point2D> route = route(connector, model);
        CachedRoute cached = entries.get(connector.id());
        return route.isEmpty() || cached == null ? null : cached.bounds();
    }

    synchronized void retainConnectorIds(Set<String> connectorIds) {
        entries.keySet().removeIf(id -> connectorIds == null || !connectorIds.contains(id));
    }

    private static CanvasBounds bounds(List<Point2D> route) {
        double minX = route.stream().mapToDouble(Point2D::getX).min().orElse(0.0);
        double minY = route.stream().mapToDouble(Point2D::getY).min().orElse(0.0);
        double maxX = route.stream().mapToDouble(Point2D::getX).max().orElse(minX + 1.0);
        double maxY = route.stream().mapToDouble(Point2D::getY).max().orElse(minY + 1.0);
        return CanvasBounds.of(minX, minY, Math.max(1.0, maxX - minX), Math.max(1.0, maxY - minY));
    }

    private static Fingerprint fingerprint(
            NodeLayout source,
            NodeLayout target,
            InteractiveCanvasModel model,
            String connectorId
    ) {
        List<Object> connectorValues = model.layoutForConnector(connectorId)
                .<List<Object>>map(layout -> List.of(
                        layout.sourceAnchor(), layout.targetAnchor(), layout.pathKind(), layout.bendPoints(),
                        layout.sourceMarker(), layout.targetMarker(), layout.sourceMarkerOrientation(),
                        layout.targetMarkerOrientation(), layout.visible()))
                .orElseGet(() -> List.of("default"));
        return new Fingerprint(CanvasBounds.from(source), CanvasBounds.from(target), connectorValues);
    }

    private record Fingerprint(CanvasBounds source, CanvasBounds target, List<Object> connectorValues) {
    }

    private record CachedRoute(Fingerprint fingerprint, List<Point2D> route, CanvasBounds bounds) {
    }
}
