package com.marcosmoreira.domainmodelstudio.application.visual;

import com.marcosmoreira.domainmodelstudio.application.layout.AutoLayoutProfile;
import com.marcosmoreira.domainmodelstudio.application.layout.DiagramObstacleMap;
import com.marcosmoreira.domainmodelstudio.application.layout.OrthogonalDiagramRoutingEngine;
import com.marcosmoreira.domainmodelstudio.application.layout.OrthogonalRouteReservationMap;
import com.marcosmoreira.domainmodelstudio.domain.diagram.DiagramElementId;
import com.marcosmoreira.domainmodelstudio.domain.layout.AnchorSide;
import com.marcosmoreira.domainmodelstudio.domain.layout.ConnectorLayout;
import com.marcosmoreira.domainmodelstudio.domain.layout.ConnectorMarker;
import com.marcosmoreira.domainmodelstudio.domain.layout.ConnectorPathKind;
import com.marcosmoreira.domainmodelstudio.domain.layout.DiagramPoint;
import com.marcosmoreira.domainmodelstudio.domain.layout.MarkerOrientation;
import com.marcosmoreira.domainmodelstudio.domain.layout.NodeLayout;
import java.util.Comparator;
import java.util.LinkedHashMap;
import java.util.LinkedHashSet;
import java.util.List;
import java.util.Locale;
import java.util.Map;
import java.util.Optional;
import java.util.Set;

/**
 * Aplica routing ortogonal avanzado únicamente a relaciones UML Clases.
 *
 * <p>La Tanda 071 fija puertos. La 072 consume esos puertos en lote, rutea primero
 * jerarquía y relaciones estructurales fuertes, reserva canales y permite compartir
 * trunks solo entre relaciones homogéneas con el mismo hub.</p>
 */
final class UmlClassOrthogonalRoutingService {

    private static final AutoLayoutProfile UML_PROFILE = new AutoLayoutProfile(
            80.0, 64.0, 72.0, 72.0, 3, 18.0, 36.0);

    private final OrthogonalDiagramRoutingEngine routingEngine = new OrthogonalDiagramRoutingEngine();
    private final UmlClassPortAssignmentPolicy portAssignmentPolicy = new UmlClassPortAssignmentPolicy();

    UmlClassRoutingContext prepare(List<NodeLayout> nodes) {
        return prepare(nodes, List.of());
    }

    UmlClassRoutingContext prepare(
            List<NodeLayout> nodes,
            List<VisualConnectorReference> references
    ) {
        List<NodeLayout> safeNodes = nodes == null ? List.of() : List.copyOf(nodes);
        List<VisualConnectorReference> safeReferences = references == null ? List.of() : List.copyOf(references);
        Map<DiagramElementId, NodeLayout> byId = new LinkedHashMap<>();
        safeNodes.forEach(node -> byId.put(node.elementId(), node));
        DiagramObstacleMap obstacleMap = DiagramObstacleMap.fromNodes(safeNodes);
        Map<DiagramElementId, UmlClassPortAssignment> assignments =
                portAssignmentPolicy.assign(safeReferences, byId, obstacleMap);
        Map<DiagramElementId, ConnectorLayout> planned = planBatch(
                safeReferences, byId, obstacleMap, assignments);
        return new UmlClassRoutingContext(Map.copyOf(byId), obstacleMap, assignments, planned);
    }

    Optional<ConnectorLayout> route(VisualConnectorReference reference, List<NodeLayout> nodes) {
        return route(reference, prepare(nodes, List.of(reference)));
    }

    Optional<ConnectorLayout> route(VisualConnectorReference reference, UmlClassRoutingContext context) {
        if (reference == null || !isUmlRelation(reference.layoutId())) return Optional.empty();
        UmlClassRoutingContext safeContext = context == null ? prepare(List.of()) : context;
        ConnectorLayout planned = safeContext.plannedLayouts().get(reference.layoutId());
        if (planned != null) return Optional.of(planned);

        NodeLayout source = safeContext.nodeById().get(reference.sourceLayoutId());
        NodeLayout target = safeContext.nodeById().get(reference.targetLayoutId());
        if (source == null || target == null) return Optional.empty();

        UmlClassPortAssignment assignment = safeContext.portAssignments().get(reference.layoutId());
        if (assignment == null) {
            assignment = portAssignmentPolicy.assignOne(
                    reference,
                    source,
                    target,
                    safeContext.nodeById(),
                    safeContext.obstacleMap());
        }
        var bendPoints = routingEngine.route(
                source,
                target,
                assignment.sourceSide(),
                assignment.targetSide(),
                safeContext.obstacleMap(),
                UML_PROFILE);
        return Optional.of(layout(reference, assignment.sourceSide(), assignment.targetSide(), bendPoints));
    }

    private Map<DiagramElementId, ConnectorLayout> planBatch(
            List<VisualConnectorReference> references,
            Map<DiagramElementId, NodeLayout> nodesById,
            DiagramObstacleMap obstacleMap,
            Map<DiagramElementId, UmlClassPortAssignment> assignments
    ) {
        List<VisualConnectorReference> umlReferences = references.stream()
                .filter(reference -> reference != null && isUmlRelation(reference.layoutId()))
                .filter(reference -> nodesById.containsKey(reference.sourceLayoutId()))
                .filter(reference -> nodesById.containsKey(reference.targetLayoutId()))
                .sorted(Comparator
                        .comparingInt((VisualConnectorReference reference) -> semanticPriority(reference.semanticKind()))
                        .thenComparing(reference -> reference.layoutId().value()))
                .toList();
        if (umlReferences.isEmpty()) return Map.of();

        Map<DiagramElementId, Set<String>> trunkKeysByRelation = trunkKeys(umlReferences, assignments);
        OrthogonalRouteReservationMap reservations = new OrthogonalRouteReservationMap();
        Map<DiagramElementId, ConnectorLayout> planned = new LinkedHashMap<>();

        for (VisualConnectorReference reference : umlReferences) {
            VisualLayoutCancellation.check();
            NodeLayout source = nodesById.get(reference.sourceLayoutId());
            NodeLayout target = nodesById.get(reference.targetLayoutId());
            UmlClassPortAssignment assignment = assignments.get(reference.layoutId());
            if (assignment == null) continue;
            Set<DiagramElementId> containerExclusions = containingEndpointContainers(source, target, nodesById);
            Set<String> trunkKeys = trunkKeysByRelation.getOrDefault(reference.layoutId(), Set.of());
            List<DiagramPoint> route = routingEngine.routePoints(
                    source,
                    target,
                    assignment.sourceSide(),
                    assignment.targetSide(),
                    obstacleMap,
                    UML_PROFILE,
                    containerExclusions,
                    reservations,
                    reference.semanticKind(),
                    trunkKeys);
            ConnectorLayout connector = layout(
                    reference,
                    assignment.sourceSide(),
                    assignment.targetSide(),
                    OrthogonalDiagramRoutingEngine.bendPointsFromRoute(route));
            planned.put(reference.layoutId(), connector);
            reservations.reserve(route, reference.semanticKind(), trunkKeys);
        }
        return Map.copyOf(planned);
    }

    private static Map<DiagramElementId, Set<String>> trunkKeys(
            List<VisualConnectorReference> references,
            Map<DiagramElementId, UmlClassPortAssignment> assignments
    ) {
        Map<String, Integer> counts = new LinkedHashMap<>();
        Map<DiagramElementId, List<String>> candidates = new LinkedHashMap<>();
        for (VisualConnectorReference reference : references) {
            UmlClassPortAssignment assignment = assignments.get(reference.layoutId());
            if (assignment == null) continue;
            String kind = normalize(reference.semanticKind());
            String sourceKey = kind + "|S|" + reference.sourceLayoutId().value() + "|" + assignment.sourceSide().name();
            String targetKey = kind + "|T|" + reference.targetLayoutId().value() + "|" + assignment.targetSide().name();
            candidates.put(reference.layoutId(), List.of(sourceKey, targetKey));
            counts.merge(sourceKey, 1, Integer::sum);
            counts.merge(targetKey, 1, Integer::sum);
        }
        Map<DiagramElementId, Set<String>> result = new LinkedHashMap<>();
        candidates.forEach((id, keys) -> {
            LinkedHashSet<String> eligible = new LinkedHashSet<>();
            keys.stream().filter(key -> counts.getOrDefault(key, 0) >= 2).forEach(eligible::add);
            result.put(id, Set.copyOf(eligible));
        });
        return Map.copyOf(result);
    }

    private static Set<DiagramElementId> containingEndpointContainers(
            NodeLayout source,
            NodeLayout target,
            Map<DiagramElementId, NodeLayout> nodesById
    ) {
        LinkedHashSet<DiagramElementId> exclusions = new LinkedHashSet<>();
        for (NodeLayout candidate : nodesById.values()) {
            if (!candidate.visible() || !candidate.elementId().value().startsWith("uml-module:")) continue;
            if (containsCenter(candidate, source) || containsCenter(candidate, target)) {
                exclusions.add(candidate.elementId());
            }
        }
        return Set.copyOf(exclusions);
    }

    private static boolean containsCenter(NodeLayout container, NodeLayout node) {
        double x = node.x() + node.width() / 2.0;
        double y = node.y() + node.height() / 2.0;
        return x >= container.x() && x <= container.x() + container.width()
                && y >= container.y() && y <= container.y() + container.height();
    }

    private static ConnectorLayout layout(
            VisualConnectorReference reference,
            AnchorSide sourceSide,
            AnchorSide targetSide,
            List<com.marcosmoreira.domainmodelstudio.domain.layout.BendPoint> bendPoints
    ) {
        return new ConnectorLayout(
                reference.layoutId(),
                reference.sourceLayoutId(),
                reference.targetLayoutId(),
                sourceSide,
                targetSide,
                ConnectorPathKind.ORTHOGONAL,
                bendPoints,
                ConnectorMarker.NONE,
                ConnectorMarker.NONE,
                MarkerOrientation.AUTO,
                MarkerOrientation.AUTO,
                true);
    }

    private static int semanticPriority(String semanticKind) {
        return switch (normalize(semanticKind)) {
            case "INHERITANCE" -> 0;
            case "IMPLEMENTATION" -> 1;
            case "COMPOSITION" -> 2;
            case "AGGREGATION" -> 3;
            case "ASSOCIATION" -> 4;
            case "DEPENDENCY" -> 5;
            default -> 6;
        };
    }

    private static String normalize(String value) {
        return value == null ? "" : value.strip().toUpperCase(Locale.ROOT);
    }

    private static boolean isUmlRelation(DiagramElementId id) {
        return id != null && id.value().startsWith("uml-relation:");
    }
}
