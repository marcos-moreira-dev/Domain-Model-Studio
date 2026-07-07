package com.marcosmoreira.domainmodelstudio.presentation.interactivecanvas;

import com.marcosmoreira.domainmodelstudio.domain.layout.ConnectorLayout;
import com.marcosmoreira.domainmodelstudio.domain.layout.NodeLayout;
import java.util.LinkedHashMap;
import java.util.List;
import java.util.Map;
import java.util.Objects;
import java.util.Optional;

/**
 * Snapshot liviano del contenido que el canvas debe pintar en este momento.
 *
 * <p>El snapshot es independiente de JavaFX. Congela nodos, conectores, layouts,
 * selección y advertencias para que la superficie canónica pueda renderizar sin tocar
 * ViewModels concretos ni familias de diagrama.</p>
 */
public final class InteractiveCanvasModel {

    private final List<InteractiveCanvasNode> nodes;
    private final List<InteractiveCanvasConnector> connectors;
    private final Map<String, NodeLayout> nodeLayouts;
    private final Map<String, ConnectorLayout> connectorLayouts;
    private final InteractiveCanvasSelection selection;
    private final List<CanvasModelWarning> warnings;
    private final CanvasBounds contentBounds;

    public InteractiveCanvasModel(
            List<InteractiveCanvasNode> nodes,
            List<InteractiveCanvasConnector> connectors,
            InteractiveCanvasSelection selection
    ) {
        this(nodes, connectors, Map.of(), Map.of(), selection, List.of());
    }

    public InteractiveCanvasModel(
            List<InteractiveCanvasNode> nodes,
            List<InteractiveCanvasConnector> connectors,
            Map<String, NodeLayout> nodeLayouts,
            Map<String, ConnectorLayout> connectorLayouts,
            InteractiveCanvasSelection selection,
            List<CanvasModelWarning> warnings
    ) {
        this.nodes = List.copyOf(nodes == null ? List.of() : nodes);
        this.connectors = List.copyOf(connectors == null ? List.of() : connectors);
        this.nodeLayouts = Map.copyOf(nodeLayouts == null ? Map.of() : nodeLayouts);
        this.connectorLayouts = Map.copyOf(connectorLayouts == null ? Map.of() : connectorLayouts);
        this.selection = Objects.requireNonNullElseGet(selection, InteractiveCanvasSelection::empty);
        this.warnings = List.copyOf(warnings == null ? List.of() : warnings);
        this.contentBounds = computeContentBounds(this.nodeLayouts);
    }

    public static InteractiveCanvasModel from(InteractiveCanvasAdapter adapter) {
        return from((CanvasReadPort) adapter, adapter.selection());
    }

    public static InteractiveCanvasModel from(CanvasReadPort readPort, InteractiveCanvasSelection selection) {
        Objects.requireNonNull(readPort, "El puerto de lectura del canvas no puede ser null");
        List<InteractiveCanvasNode> nodes = List.copyOf(readPort.nodes());
        List<InteractiveCanvasConnector> connectors = List.copyOf(readPort.connectors());
        Map<String, NodeLayout> nodeLayouts = new LinkedHashMap<>();
        Map<String, ConnectorLayout> connectorLayouts = new LinkedHashMap<>();
        List<CanvasModelWarning> warnings = new java.util.ArrayList<>();

        for (InteractiveCanvasNode node : nodes) {
            if (!node.visible()) {
                continue;
            }
            Optional<NodeLayout> layout = readPort.layoutForNode(node.id());
            if (layout.isPresent()) {
                nodeLayouts.put(node.id(), layout.get());
            } else {
                warnings.add(CanvasModelWarning.missingNodeLayout(node.id()));
            }
        }
        for (InteractiveCanvasConnector connector : connectors) {
            if (!connector.visible()) {
                continue;
            }
            Optional<ConnectorLayout> layout = readPort.layoutForConnector(connector.id());
            if (layout.isPresent()) {
                connectorLayouts.put(connector.id(), layout.get());
            } else {
                warnings.add(CanvasModelWarning.missingConnectorLayout(connector.id()));
            }
        }
        return new InteractiveCanvasModel(nodes, connectors, nodeLayouts, connectorLayouts, selection, warnings);
    }

    public List<InteractiveCanvasNode> nodes() {
        return nodes;
    }

    public List<InteractiveCanvasConnector> connectors() {
        return connectors;
    }

    public List<InteractiveCanvasNode> visibleNodes() {
        return nodes.stream().filter(InteractiveCanvasNode::visible).toList();
    }

    public List<InteractiveCanvasConnector> visibleConnectors() {
        return connectors.stream().filter(InteractiveCanvasConnector::visible).toList();
    }

    public Optional<NodeLayout> layoutForNode(String nodeId) {
        return Optional.ofNullable(nodeLayouts.get(normalize(nodeId)));
    }

    public Optional<ConnectorLayout> layoutForConnector(String connectorId) {
        return Optional.ofNullable(connectorLayouts.get(normalize(connectorId)));
    }

    public Map<String, NodeLayout> nodeLayouts() {
        return Map.copyOf(nodeLayouts);
    }

    public Map<String, ConnectorLayout> connectorLayouts() {
        return Map.copyOf(connectorLayouts);
    }

    public InteractiveCanvasSelection selection() {
        return selection;
    }

    public List<CanvasModelWarning> warnings() {
        return warnings;
    }

    public boolean hasWarnings() {
        return !warnings.isEmpty();
    }

    public Optional<CanvasBounds> contentBounds() {
        return Optional.ofNullable(contentBounds);
    }

    /**
     * Proyecta una vista materializable conservando la selección completa.
     * El snapshot original no se modifica y sigue disponible para exportación e interacción semántica.
     */
    public InteractiveCanvasModel materializedView(
            List<InteractiveCanvasNode> materializedNodes,
            List<InteractiveCanvasConnector> materializedConnectors
    ) {
        List<InteractiveCanvasNode> safeNodes = List.copyOf(materializedNodes == null ? List.of() : materializedNodes);
        List<InteractiveCanvasConnector> safeConnectors = List.copyOf(materializedConnectors == null ? List.of() : materializedConnectors);
        Map<String, NodeLayout> projectedNodeLayouts = new LinkedHashMap<>();
        for (InteractiveCanvasNode node : safeNodes) {
            NodeLayout layout = nodeLayouts.get(normalize(node.id()));
            if (layout != null) {
                projectedNodeLayouts.put(node.id(), layout);
            }
        }
        Map<String, ConnectorLayout> projectedConnectorLayouts = new LinkedHashMap<>();
        for (InteractiveCanvasConnector connector : safeConnectors) {
            ConnectorLayout layout = connectorLayouts.get(normalize(connector.id()));
            if (layout != null) {
                projectedConnectorLayouts.put(connector.id(), layout);
            }
            // Una ruta puede cruzar el viewport con ambos extremos fuera. Conservamos solo
            // esos layouts auxiliares (sin materializar sus nodos JavaFX) para geometría,
            // etiquetas e hit-testing del conector visible.
            NodeLayout sourceLayout = nodeLayouts.get(normalize(connector.sourceNodeId()));
            if (sourceLayout != null) {
                projectedNodeLayouts.putIfAbsent(connector.sourceNodeId(), sourceLayout);
            }
            NodeLayout targetLayout = nodeLayouts.get(normalize(connector.targetNodeId()));
            if (targetLayout != null) {
                projectedNodeLayouts.putIfAbsent(connector.targetNodeId(), targetLayout);
            }
        }
        return new InteractiveCanvasModel(
                safeNodes,
                safeConnectors,
                projectedNodeLayouts,
                projectedConnectorLayouts,
                selection,
                warnings);
    }

    public boolean isEmpty() {
        return nodes.isEmpty() && connectors.isEmpty();
    }

    private static CanvasBounds computeContentBounds(Map<String, NodeLayout> layouts) {
        CanvasBounds bounds = null;
        for (NodeLayout layout : layouts.values()) {
            if (!layout.visible()) {
                continue;
            }
            CanvasBounds current = CanvasBounds.from(layout);
            bounds = bounds == null ? current : CanvasBounds.union(bounds, current);
        }
        return bounds;
    }

    private static String normalize(String value) {
        return Objects.toString(value, "").strip();
    }
}
