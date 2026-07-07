package com.marcosmoreira.domainmodelstudio.application.visual;

import com.marcosmoreira.domainmodelstudio.domain.diagram.DiagramElementId;
import com.marcosmoreira.domainmodelstudio.domain.layout.ConnectorLayout;
import com.marcosmoreira.domainmodelstudio.domain.layout.NodeLayout;
import java.util.ArrayList;
import java.util.LinkedHashMap;
import java.util.List;
import java.util.Map;

/**
 * Rutea relaciones de la proyección activa, incluidas agregaciones efímeras de overview.
 *
 * <p>No persiste conectores sintéticos en el modelo UML. Convierte la proyección visible
 * en referencias visuales, reutiliza el plan avanzado 072 y devuelve layouts transitorios.</p>
 */
public final class UmlClassProjectedRelationRoutingService {

    private final UmlClassOrthogonalRoutingService routingService = new UmlClassOrthogonalRoutingService();

    public Map<DiagramElementId, ConnectorLayout> route(
            List<UmlClassProjectedRelation> relations,
            List<NodeLayout> visibleNodes
    ) {
        List<UmlClassProjectedRelation> safeRelations = relations == null ? List.of() : List.copyOf(relations);
        List<NodeLayout> safeNodes = visibleNodes == null ? List.of() : List.copyOf(visibleNodes);
        if (safeRelations.isEmpty() || safeNodes.isEmpty()) return Map.of();

        List<VisualConnectorReference> references = new ArrayList<>();
        for (UmlClassProjectedRelation relation : safeRelations) {
            references.add(new VisualConnectorReference(
                    VisualElementLayoutIds.umlRelation(relation.id()),
                    endpointLayoutId(relation.source()),
                    endpointLayoutId(relation.target()),
                    relation.kind().name()));
        }
        UmlClassRoutingContext context = routingService.prepare(safeNodes, references);
        Map<DiagramElementId, ConnectorLayout> result = new LinkedHashMap<>();
        for (VisualConnectorReference reference : references) {
            routingService.route(reference, context)
                    .ifPresent(layout -> result.put(reference.layoutId(), layout));
        }
        return Map.copyOf(result);
    }

    private static DiagramElementId endpointLayoutId(UmlClassProjectionEndpoint endpoint) {
        return endpoint.kind() == UmlClassProjectionEndpointKind.MODULE
                ? VisualElementLayoutIds.umlModule(endpoint.id())
                : VisualElementLayoutIds.umlClass(endpoint.id());
    }
}
