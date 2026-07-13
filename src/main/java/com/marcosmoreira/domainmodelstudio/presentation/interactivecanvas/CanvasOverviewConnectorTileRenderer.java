package com.marcosmoreira.domainmodelstudio.presentation.interactivecanvas;

import java.util.ArrayList;
import java.util.List;
import javafx.geometry.Point2D;
import javafx.scene.Node;
import javafx.scene.canvas.Canvas;
import javafx.scene.canvas.GraphicsContext;
import javafx.scene.paint.Color;
import javafx.scene.transform.Scale;

/** Rasteriza relaciones de overview en mosaicos pequeños para evitar miles de nodos JavaFX. */
final class CanvasOverviewConnectorTileRenderer {

    private static final double TILE_MARGIN = 180.0;
    private static final int MAX_TILES = 12;
    private static final double MAX_TILE_PIXELS = 1024.0;
    private static final double MIN_RASTER_SCALE = 0.04;

    private CanvasOverviewConnectorTileRenderer() {
    }

    static List<Node> render(
            List<InteractiveCanvasConnector> connectors,
            InteractiveCanvasModel model,
            CanvasBounds viewport,
            CanvasConnectorRouteCache routeCache,
            double zoomFactor,
            CanvasEmphasisPort emphasisPort
    ) {
        CanvasBounds area = viewport.expandedBy(TILE_MARGIN);
        double aspect = area.width() / Math.max(1.0, area.height());
        int columns = Math.max(1, Math.min(MAX_TILES,
                (int) Math.round(Math.sqrt(MAX_TILES * aspect))));
        int rows = Math.max(1, MAX_TILES / columns);
        double tileWidth = area.width() / columns;
        double tileHeight = area.height() / rows;
        double safeZoom = Double.isFinite(zoomFactor) && zoomFactor > 0.0 ? zoomFactor : 1.0;
        List<OverviewRoute> routes = prepareRoutes(connectors, model, routeCache, emphasisPort);
        List<Node> tiles = new ArrayList<>();
        for (int row = 0; row < rows; row++) {
            for (int column = 0; column < columns; column++) {
                CanvasBounds tileBounds = tileBounds(area, column, row, tileWidth, tileHeight);
                Canvas tile = renderTile(routes, tileBounds, safeZoom);
                if (tile != null) tiles.add(tile);
            }
        }
        return tiles;
    }

    private static Canvas renderTile(
            List<OverviewRoute> routes,
            CanvasBounds bounds,
            double zoomFactor
    ) {
        double rasterScale = rasterScale(bounds, zoomFactor);
        Canvas canvas = new Canvas(
                Math.max(1.0, bounds.width() * rasterScale),
                Math.max(1.0, bounds.height() * rasterScale));
        canvas.setLayoutX(bounds.x());
        canvas.setLayoutY(bounds.y());
        canvas.getTransforms().add(new Scale(1.0 / rasterScale, 1.0 / rasterScale, 0.0, 0.0));
        canvas.setManaged(false);
        canvas.setMouseTransparent(true);
        GraphicsContext graphics = canvas.getGraphicsContext2D();
        int rendered = 0;
        for (OverviewRoute overview : routes) {
            if (!overview.bounds().intersects(bounds)) continue;
            List<Point2D> route = overview.points();
            graphics.setStroke(overview.selected() ? Color.web("#2E6EB5")
                    : Color.web("#7890AA", 0.68 * overview.opacity()));
            double screenWidth = overview.selected() ? 1.8 : 0.8;
            graphics.setLineWidth(screenWidth * rasterScale / zoomFactor);
            graphics.beginPath();
            graphics.moveTo(
                    (route.getFirst().getX() - bounds.x()) * rasterScale,
                    (route.getFirst().getY() - bounds.y()) * rasterScale);
            for (int index = 1; index < route.size(); index++) {
                graphics.lineTo(
                        (route.get(index).getX() - bounds.x()) * rasterScale,
                        (route.get(index).getY() - bounds.y()) * rasterScale);
            }
            graphics.stroke();
            rendered++;
        }
        if (rendered == 0) return null;
        // Canvas ya es una superficie raster. Cachearlo de nuevo obliga a Prism/D3D a
        // duplicar texturas grandes y puede agotar RTTexture durante un zoom extremo.
        canvas.getStyleClass().add("interactive-canvas-overview-connector-tile");
        return canvas;
    }

    private static List<OverviewRoute> prepareRoutes(
            List<InteractiveCanvasConnector> connectors,
            InteractiveCanvasModel model,
            CanvasConnectorRouteCache routeCache,
            CanvasEmphasisPort emphasisPort
    ) {
        List<OverviewRoute> routes = new ArrayList<>(connectors.size());
        for (InteractiveCanvasConnector connector : connectors) {
            List<Point2D> points = routeCache.route(connector, model);
            if (points.size() < 2) continue;
            double opacity = emphasisPort == null ? 1.0 : emphasisPort.opacityForConnector(connector.id());
            routes.add(new OverviewRoute(points, routeBounds(points),
                    model.selection().isConnectorSelected(connector.id()), Math.max(0.0, Math.min(1.0, opacity))));
        }
        return routes;
    }

    private static double rasterScale(CanvasBounds bounds, double zoomFactor) {
        double scale = Math.max(MIN_RASTER_SCALE, Math.min(1.0, zoomFactor));
        scale = Math.min(scale, MAX_TILE_PIXELS / Math.max(1.0, bounds.width()));
        scale = Math.min(scale, MAX_TILE_PIXELS / Math.max(1.0, bounds.height()));
        return Math.max(1.0 / MAX_TILE_PIXELS, scale);
    }

    private static CanvasBounds routeBounds(List<Point2D> route) {
        double minX = Double.POSITIVE_INFINITY;
        double minY = Double.POSITIVE_INFINITY;
        double maxX = Double.NEGATIVE_INFINITY;
        double maxY = Double.NEGATIVE_INFINITY;
        for (Point2D point : route) {
            minX = Math.min(minX, point.getX());
            minY = Math.min(minY, point.getY());
            maxX = Math.max(maxX, point.getX());
            maxY = Math.max(maxY, point.getY());
        }
        return CanvasBounds.of(minX, minY, Math.max(1.0, maxX - minX), Math.max(1.0, maxY - minY));
    }

    private static CanvasBounds tileBounds(
            CanvasBounds area, int column, int row, double tileWidth, double tileHeight
    ) {
        double x = area.x() + column * tileWidth;
        double y = area.y() + row * tileHeight;
        return CanvasBounds.of(x, y,
                Math.max(1.0, Math.min(tileWidth, area.right() - x)),
                Math.max(1.0, Math.min(tileHeight, area.bottom() - y)));
    }

    private record OverviewRoute(List<Point2D> points, CanvasBounds bounds, boolean selected, double opacity) {
    }
}
