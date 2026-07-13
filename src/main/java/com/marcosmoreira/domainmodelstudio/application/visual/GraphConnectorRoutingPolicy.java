package com.marcosmoreira.domainmodelstudio.application.visual;

import com.marcosmoreira.domainmodelstudio.domain.diagram.DiagramElementId;
import com.marcosmoreira.domainmodelstudio.domain.diagram.DiagramProject;
import com.marcosmoreira.domainmodelstudio.domain.layout.*;
import java.util.*;

/** Rutas ortogonales con pequeños abanicos para los dos perfiles de grafo. */
final class GraphConnectorRoutingPolicy {
    Map<DiagramElementId, ConnectorLayout> routes(
            List<VisualConnectorReference> references,
            List<NodeLayout> nodes
    ) {
        Map<DiagramElementId, NodeLayout> byId = new HashMap<>();
        nodes.forEach(node -> byId.put(node.elementId(), node));
        Map<DiagramElementId, List<VisualConnectorReference>> bySource = new LinkedHashMap<>();
        for (VisualConnectorReference reference : references) {
            if (supports(reference)) bySource.computeIfAbsent(reference.sourceLayoutId(), ignored -> new ArrayList<>()).add(reference);
        }
        Map<DiagramElementId, ConnectorLayout> result = new LinkedHashMap<>();
        int total = bySource.values().stream().mapToInt(List::size).sum();
        int routed = 0;
        for (List<VisualConnectorReference> siblings : bySource.values()) {
            siblings.sort(Comparator.comparing(item -> item.layoutId().value()));
            for (int index = 0; index < siblings.size(); index++) {
                VisualLayoutCancellation.check();
                VisualLayoutProgress.report("Enrutando flecha " + (routed + 1) + " de " + total + "…",
                        0.84 + 0.10 * routed / Math.max(1.0, total));
                VisualConnectorReference reference = siblings.get(index);
                NodeLayout source = byId.get(reference.sourceLayoutId()), target = byId.get(reference.targetLayoutId());
                if (source != null && target != null) result.put(reference.layoutId(), route(reference, source, target));
                routed++;
            }
        }
        return Map.copyOf(result);
    }

    private static ConnectorLayout route(VisualConnectorReference reference, NodeLayout source, NodeLayout target) {
        double sourceX = source.x() + source.width() / 2.0, sourceY = source.y() + source.height() / 2.0;
        double targetX = target.x() + target.width() / 2.0, targetY = target.y() + target.height() / 2.0;
        boolean horizontal = Math.abs(targetX - sourceX) >= Math.abs(targetY - sourceY);
        AnchorSide sourceAnchor, targetAnchor;
        if (horizontal) {
            sourceAnchor = targetX >= sourceX ? AnchorSide.RIGHT : AnchorSide.LEFT;
            targetAnchor = targetX >= sourceX ? AnchorSide.LEFT : AnchorSide.RIGHT;
        } else {
            sourceAnchor = targetY >= sourceY ? AnchorSide.BOTTOM : AnchorSide.TOP;
            targetAnchor = targetY >= sourceY ? AnchorSide.TOP : AnchorSide.BOTTOM;
        }
        return new ConnectorLayout(reference.layoutId(), reference.sourceLayoutId(), reference.targetLayoutId(),
                sourceAnchor, targetAnchor, ConnectorPathKind.STRAIGHT, List.of(),
                ConnectorMarker.NONE, ConnectorMarker.NONE, MarkerOrientation.AUTO, MarkerOrientation.AUTO, true);
    }

    /** Migra únicamente los dos codos técnicos que generaban versiones anteriores del routing de grafos. */
    DiagramProject normalizeLegacyAutomaticRoutes(DiagramProject project) {
        DiagramLayout active = project.layouts().activeLayout();
        Map<DiagramElementId, NodeLayout> nodes = new HashMap<>();
        active.nodes().forEach(node -> nodes.put(node.elementId(), node));
        List<ConnectorLayout> connectors = new ArrayList<>(active.connectors().size());
        boolean changed = false;
        for (ConnectorLayout connector : active.connectors()) {
            NodeLayout source = nodes.get(connector.sourceElementId());
            NodeLayout target = nodes.get(connector.targetElementId());
            if (supports(connector.connectorId().value()) && isLegacyAutomaticRoute(connector, source, target)) {
                connectors.add(withoutAutomaticBends(connector));
                changed = true;
            } else connectors.add(connector);
        }
        if (!changed) return project;
        DiagramLayout cleaned = new DiagramLayout(active.notation(), active.nodes(), connectors);
        return project.withLayouts(project.layouts().withLayout(cleaned));
    }

    static boolean isLegacyAutomaticRoute(ConnectorLayout connector, NodeLayout source, NodeLayout target) {
        if (connector == null || source == null || target == null
                || connector.pathKind() != ConnectorPathKind.ORTHOGONAL || connector.bendPoints().size() != 2) return false;
        BendPoint first = connector.bendPoints().get(0), second = connector.bendPoints().get(1);
        double sourceX = source.x() + source.width() / 2.0, sourceY = source.y() + source.height() / 2.0;
        double targetX = target.x() + target.width() / 2.0, targetY = target.y() + target.height() / 2.0;
        return (same(first.x(), second.x()) && same(first.y(), sourceY) && same(second.y(), targetY))
                || (same(first.y(), second.y()) && same(first.x(), sourceX) && same(second.x(), targetX));
    }

    private static ConnectorLayout withoutAutomaticBends(ConnectorLayout connector) {
        return new ConnectorLayout(connector.connectorId(), connector.sourceElementId(), connector.targetElementId(),
                connector.sourceAnchor(), connector.targetAnchor(), ConnectorPathKind.STRAIGHT, List.of(),
                connector.sourceMarker(), connector.targetMarker(), connector.sourceMarkerOrientation(),
                connector.targetMarkerOrientation(), connector.labelOffsetX(), connector.labelOffsetY(), connector.visible());
    }

    private static boolean same(double first, double second) { return Math.abs(first - second) < 0.01; }

    static boolean supports(VisualConnectorReference reference) {
        return supports(reference.layoutId().value());
    }

    private static boolean supports(String id) {
        return id.startsWith("free-graph-edge:") || id.startsWith("logical-business-graph-edge:");
    }
}
