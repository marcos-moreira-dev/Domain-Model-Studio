package com.marcosmoreira.domainmodelstudio.presentation.interactivecanvas;

import static org.junit.jupiter.api.Assertions.assertNotSame;
import static org.junit.jupiter.api.Assertions.assertSame;

import com.marcosmoreira.domainmodelstudio.domain.layout.NodeLayout;
import java.util.List;
import java.util.Map;
import org.junit.jupiter.api.Test;

class CanvasConnectorRouteCacheTest {

    @Test void reusesStableRouteAndInvalidatesItWhenAnEndpointMoves() {
        InteractiveCanvasConnector connector = InteractiveCanvasConnector.between("r", "a", "b", "");
        CanvasConnectorRouteCache cache = new CanvasConnectorRouteCache();
        InteractiveCanvasModel first = model(connector, NodeLayout.at("b", 400, 40, 100, 60));

        List<javafx.geometry.Point2D> route = cache.route(connector, first);
        assertSame(route, cache.route(connector, first));

        InteractiveCanvasModel moved = model(connector, NodeLayout.at("b", 700, 40, 100, 60));
        assertNotSame(route, cache.route(connector, moved));
    }

    private static InteractiveCanvasModel model(
            InteractiveCanvasConnector connector,
            NodeLayout target
    ) {
        return new InteractiveCanvasModel(
                List.of(InteractiveCanvasNode.of("a", "A", "node"),
                        InteractiveCanvasNode.of("b", "B", "node")),
                List.of(connector),
                Map.of("a", NodeLayout.at("a", 20, 40, 100, 60), "b", target),
                Map.of(),
                InteractiveCanvasSelection.empty(),
                List.of());
    }
}
