package com.marcosmoreira.domainmodelstudio.application.visual;

import com.marcosmoreira.domainmodelstudio.application.layout.DiagramObstacleMap;
import com.marcosmoreira.domainmodelstudio.domain.diagram.DiagramElementId;
import com.marcosmoreira.domainmodelstudio.domain.layout.ConnectorLayout;
import com.marcosmoreira.domainmodelstudio.domain.layout.NodeLayout;
import java.util.Map;

/** Índices y plan reutilizable para rutar un lote UML sin reconstruirlo por arista. */
record UmlClassRoutingContext(
        Map<DiagramElementId, NodeLayout> nodeById,
        DiagramObstacleMap obstacleMap,
        Map<DiagramElementId, UmlClassPortAssignment> portAssignments,
        Map<DiagramElementId, ConnectorLayout> plannedLayouts
) {
    UmlClassRoutingContext {
        nodeById = Map.copyOf(nodeById == null ? Map.of() : nodeById);
        portAssignments = Map.copyOf(portAssignments == null ? Map.of() : portAssignments);
        plannedLayouts = Map.copyOf(plannedLayouts == null ? Map.of() : plannedLayouts);
    }

    UmlClassRoutingContext(
            Map<DiagramElementId, NodeLayout> nodeById,
            DiagramObstacleMap obstacleMap,
            Map<DiagramElementId, UmlClassPortAssignment> portAssignments
    ) {
        this(nodeById, obstacleMap, portAssignments, Map.of());
    }
}
