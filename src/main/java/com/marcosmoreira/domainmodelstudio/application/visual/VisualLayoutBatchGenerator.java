package com.marcosmoreira.domainmodelstudio.application.visual;

import com.marcosmoreira.domainmodelstudio.domain.diagram.DiagramElementId;
import com.marcosmoreira.domainmodelstudio.domain.layout.*;
import java.util.ArrayList;
import java.util.LinkedHashMap;
import java.util.List;
import java.util.Map;

/** Materializa tandas de nodos y conectores durante una regeneración completa. */
final class VisualLayoutBatchGenerator {
    private final DefaultVisualLayoutGenerator generator;
    private final UmlClassOrthogonalRoutingService umlRouting;
    private final GraphConnectorRoutingPolicy graphRouting;

    VisualLayoutBatchGenerator(DefaultVisualLayoutGenerator generator,
                               UmlClassOrthogonalRoutingService umlRouting,
                               GraphConnectorRoutingPolicy graphRouting) {
        this.generator = generator;
        this.umlRouting = umlRouting;
        this.graphRouting = graphRouting;
    }

    List<NodeLayout> nodes(List<VisualNodeReference> references) {
        Map<DiagramElementId, DiagramPoint> positions = generator.positionsFor(references);
        List<NodeLayout> result = new ArrayList<>();
        for (int index = 0; index < references.size(); index++) {
            VisualLayoutCancellation.check();
            VisualLayoutProgress.report("Ubicando nodo " + (index + 1) + " de " + references.size() + "…",
                    0.72 + 0.10 * index / Math.max(1.0, references.size()));
            VisualNodeReference reference = references.get(index);
            DiagramPoint point = positions.getOrDefault(reference.layoutId(), generator.positionFor(reference));
            result.add(new NodeLayout(reference.layoutId(), point,
                    DiagramSize.of(reference.preferredWidth(), reference.preferredHeight()), true, false));
        }
        return List.copyOf(result);
    }

    List<ConnectorLayout> connectors(List<VisualConnectorReference> references, List<NodeLayout> nodes) {
        List<VisualConnectorReference> safe = references == null ? List.of() : references;
        boolean hasNonGraphConnector = safe.stream().anyMatch(reference -> !GraphConnectorRoutingPolicy.supports(reference));
        UmlClassRoutingContext context = hasNonGraphConnector ? umlRouting.prepare(nodes, safe) : null;
        Map<DiagramElementId, ConnectorLayout> graphRoutes = graphRouting.routes(safe, nodes);
        List<ConnectorLayout> result = new ArrayList<>();
        for (int index = 0; index < safe.size(); index++) {
            VisualLayoutCancellation.check();
            VisualLayoutProgress.report("Finalizando relación " + (index + 1) + " de " + safe.size() + "…",
                    0.95 + 0.04 * index / Math.max(1.0, safe.size()));
            VisualConnectorReference reference = safe.get(index);
            ConnectorLayout graphRoute = graphRoutes.get(reference.layoutId());
            result.add(graphRoute != null ? graphRoute : routedOrStraight(reference, context));
        }
        return List.copyOf(result);
    }

    static List<NodeLayout> preserveNodeOrder(DiagramLayout active, List<NodeLayout> reconciled) {
        Map<DiagramElementId, NodeLayout> byId = new LinkedHashMap<>();
        reconciled.forEach(node -> byId.put(node.elementId(), node));
        List<NodeLayout> ordered = new ArrayList<>();
        for (NodeLayout existing : active.nodes()) {
            NodeLayout replacement = byId.remove(existing.elementId());
            if (replacement != null) ordered.add(replacement);
        }
        ordered.addAll(byId.values());
        return ordered;
    }

    static ConnectorLayout withCurrentEndpoints(ConnectorLayout existing, VisualConnectorReference reference) {
        return new ConnectorLayout(existing.connectorId(), reference.sourceLayoutId(), reference.targetLayoutId(),
                existing.sourceAnchor(), existing.targetAnchor(), existing.pathKind(), existing.bendPoints(),
                existing.sourceMarker(), existing.targetMarker(), existing.sourceMarkerOrientation(),
                existing.targetMarkerOrientation(), existing.labelOffsetX(), existing.labelOffsetY(), existing.visible());
    }

    private ConnectorLayout routedOrStraight(VisualConnectorReference reference, UmlClassRoutingContext context) {
        if (context == null) return straight(reference);
        return umlRouting.route(reference, context).orElseGet(() -> straight(reference));
    }

    private ConnectorLayout straight(VisualConnectorReference reference) {
        return new ConnectorLayout(
                reference.layoutId(), reference.sourceLayoutId(), reference.targetLayoutId(), null, null,
                ConnectorPathKind.STRAIGHT, List.of(), ConnectorMarker.NONE, ConnectorMarker.NONE,
                MarkerOrientation.AUTO, MarkerOrientation.AUTO, true);
    }
}
