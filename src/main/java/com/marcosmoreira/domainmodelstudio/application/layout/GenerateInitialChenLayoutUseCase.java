package com.marcosmoreira.domainmodelstudio.application.layout;

import com.marcosmoreira.domainmodelstudio.domain.diagram.DiagramElementId;
import com.marcosmoreira.domainmodelstudio.domain.diagram.DiagramModel;
import com.marcosmoreira.domainmodelstudio.domain.diagram.DiagramProject;
import com.marcosmoreira.domainmodelstudio.domain.er.AttributeElement;
import com.marcosmoreira.domainmodelstudio.domain.er.EntityElement;
import com.marcosmoreira.domainmodelstudio.domain.er.RelationshipElement;
import com.marcosmoreira.domainmodelstudio.domain.layout.AnchorSide;
import com.marcosmoreira.domainmodelstudio.domain.layout.BendPoint;
import com.marcosmoreira.domainmodelstudio.domain.layout.ConnectorLayout;
import com.marcosmoreira.domainmodelstudio.domain.layout.ConnectorMarker;
import com.marcosmoreira.domainmodelstudio.domain.layout.ConnectorPathKind;
import com.marcosmoreira.domainmodelstudio.domain.layout.DiagramLayout;
import com.marcosmoreira.domainmodelstudio.domain.layout.DiagramLayouts;
import com.marcosmoreira.domainmodelstudio.domain.layout.DiagramPoint;
import com.marcosmoreira.domainmodelstudio.domain.layout.DiagramSize;
import com.marcosmoreira.domainmodelstudio.domain.layout.MarkerOrientation;
import com.marcosmoreira.domainmodelstudio.domain.layout.NodeLayout;
import com.marcosmoreira.domainmodelstudio.domain.notation.NotationType;
import java.util.ArrayList;
import java.util.LinkedHashMap;
import java.util.List;
import java.util.Map;
import java.util.Objects;

/**
 * Genera el primer layout Chen para un proyecto importado.
 *
 * <p>Responsabilidad única: transformar un modelo semántico ya validable en posiciones
 * iniciales. No dibuja JavaFX, no lee archivos y no decide estilos. La presentación puede
 * usar este layout como punto de partida para renderizar rectángulos, óvalos, rombos y
 * conectores.</p>
 */
public final class GenerateInitialChenLayoutUseCase {

    private final ConceptualEntityOrdering entityOrdering = new ConceptualEntityOrdering();
    private final OrthogonalDiagramRoutingEngine routingEngine = new OrthogonalDiagramRoutingEngine();
    private final ConceptualLabelSizePolicy labelSizePolicy = new ConceptualLabelSizePolicy();

    public DiagramProject generate(DiagramProject project) {
        Objects.requireNonNull(project, "El proyecto no puede ser null");
        DiagramLayout chenLayout = generateLayout(project.model());
        DiagramLayouts updatedLayouts = project.layouts()
                .withLayout(chenLayout)
                .withActiveNotation(NotationType.CHEN);
        return project.withLayouts(updatedLayouts);
    }

    public DiagramLayout generateLayout(DiagramModel model) {
        Objects.requireNonNull(model, "El modelo no puede ser null");
        List<NodeLayout> nodes = new ArrayList<>();
        List<ConnectorLayout> connectors = new ArrayList<>();
        Map<DiagramElementId, NodeLayout> entityLayouts = new LinkedHashMap<>();
        Map<String, Integer> relationshipPairCounters = new LinkedHashMap<>();
        AutoLayoutProfile profile = AutoLayoutProfile.chen(model.entities().size());

        int entityIndex = 0;
        for (EntityElement entity : entityOrdering.order(model)) {
            NodeLayout entityLayout = entityLayout(entity, entityIndex++, profile);
            entityLayouts.put(entity.id(), entityLayout);
            nodes.add(entityLayout);
            nodes.addAll(attributeLayouts(entity, entityLayout));
            connectors.addAll(attributeConnectors(entity));
        }

        for (RelationshipElement relationship : model.relationships()) {
            int pairIndex = relationshipPairCounters.merge(pairKey(relationship), 1, Integer::sum) - 1;
            NodeLayout relationshipLayout = relationshipLayout(relationship, entityLayouts, pairIndex);
            nodes.add(moveToFreeSpot(relationshipLayout, nodes));
        }

        DiagramObstacleMap obstacleMap = DiagramObstacleMap.fromNodes(nodes);
        Map<DiagramElementId, NodeLayout> allLayouts = indexNodes(nodes);
        for (RelationshipElement relationship : model.relationships()) {
            NodeLayout relationshipLayout = allLayouts.get(relationship.id());
            NodeLayout fromLayout = allLayouts.get(relationship.fromEntityId());
            NodeLayout toLayout = allLayouts.get(relationship.toEntityId());
            if (relationshipLayout == null || fromLayout == null || toLayout == null) {
                continue;
            }
            connectors.add(relationshipConnector(
                    connectorId(relationship.id(), "from"),
                    relationship.fromEntityId(),
                    relationship.id(),
                    fromLayout,
                    relationshipLayout,
                    obstacleMap,
                    profile
            ));
            connectors.add(relationshipConnector(
                    connectorId(relationship.id(), "to"),
                    relationship.id(),
                    relationship.toEntityId(),
                    relationshipLayout,
                    toLayout,
                    obstacleMap,
                    profile
            ));
        }

        return new DiagramLayout(NotationType.CHEN, nodes, connectors);
    }

    private NodeLayout entityLayout(EntityElement entity, int index, AutoLayoutProfile profile) {
        int column = index % profile.preferredColumns();
        int row = index / profile.preferredColumns();
        double x = profile.startX() + column * profile.horizontalGap();
        double y = profile.startY() + row * profile.verticalGap();
        return new NodeLayout(
                entity.id(),
                DiagramPoint.of(x, y),
                labelSizePolicy.chenEntitySize(entity),
                true,
                false
        );
    }

    private List<NodeLayout> attributeLayouts(EntityElement entity, NodeLayout entityLayout) {
        List<AttributeElement> attributes = entity.attributes();
        if (attributes.isEmpty()) {
            return List.of();
        }

        List<NodeLayout> layouts = new ArrayList<>();
        double entityCenterX = centerX(entityLayout);
        double entityCenterY = centerY(entityLayout);
        double step = (Math.PI * 2.0) / attributes.size();
        double initialAngle = -Math.PI / 2.0;
        double maxAttributeWidth = attributes.stream()
                .mapToDouble(attribute -> labelSizePolicy.chenAttributeSize(attribute).width())
                .max().orElse(ChenLayoutDefaults.ATTRIBUTE_WIDTH);
        double maxAttributeHeight = attributes.stream()
                .mapToDouble(attribute -> labelSizePolicy.chenAttributeSize(attribute).height())
                .max().orElse(ChenLayoutDefaults.ATTRIBUTE_HEIGHT);
        double sinHalfStep = Math.sin(Math.PI / attributes.size());
        double radiusX = Math.max(ChenLayoutDefaults.ATTRIBUTE_RADIUS_X,
                (maxAttributeWidth + 28.0) / (2.0 * sinHalfStep));
        double radiusY = Math.max(ChenLayoutDefaults.ATTRIBUTE_RADIUS_Y,
                (maxAttributeHeight + 14.0) / (2.0 * sinHalfStep));

        for (int index = 0; index < attributes.size(); index++) {
            AttributeElement attribute = attributes.get(index);
            double angle = initialAngle + index * step;
            DiagramSize attributeSize = labelSizePolicy.chenAttributeSize(attribute);
            double x = entityCenterX + Math.cos(angle) * radiusX
                    - attributeSize.width() / 2.0;
            double y = entityCenterY + Math.sin(angle) * radiusY
                    - attributeSize.height() / 2.0;
            NodeLayout candidate = new NodeLayout(
                    attribute.id(),
                    DiagramPoint.of(x, y),
                    attributeSize,
                    true,
                    false
            );
            layouts.add(pushOutUntilClear(layouts, candidate, entityCenterX, entityCenterY));
        }
        return layouts;
    }

    private NodeLayout pushOutUntilClear(List<NodeLayout> placed, NodeLayout candidate,
                                        double centerX, double centerY) {
        for (int attempt = 0; attempt < 200; attempt++) {
            boolean clear = true;
            for (NodeLayout other : placed) {
                if (overlaps(candidate, other)) {
                    clear = false;
                    break;
                }
            }
            if (clear) {
                return candidate;
            }
            double dx = candidate.x() + candidate.width() / 2.0 - centerX;
            double dy = candidate.y() + candidate.height() / 2.0 - centerY;
            double length = Math.max(1.0, Math.hypot(dx, dy));
            candidate = candidate.movedTo(candidate.x() + dx / length * 12.0,
                    candidate.y() + dy / length * 12.0);
        }
        return candidate;
    }

    private boolean overlaps(NodeLayout a, NodeLayout b) {
        return a.x() < b.x() + b.width() && b.x() < a.x() + a.width()
                && a.y() < b.y() + b.height() && b.y() < a.y() + a.height();
    }

    private List<ConnectorLayout> attributeConnectors(EntityElement entity) {
        List<ConnectorLayout> connectors = new ArrayList<>();
        for (AttributeElement attribute : entity.attributes()) {
            connectors.add(new ConnectorLayout(
                    connectorId(entity.id(), "attr", attribute.id().value()),
                    entity.id(),
                    attribute.id(),
                    AnchorSide.AUTO,
                    AnchorSide.AUTO,
                    ConnectorPathKind.STRAIGHT,
                    List.of(),
                    ConnectorMarker.NONE,
                    ConnectorMarker.NONE,
                    MarkerOrientation.AUTO,
                    MarkerOrientation.AUTO,
                    true
            ));
        }
        return connectors;
    }

    private NodeLayout relationshipLayout(
            RelationshipElement relationship,
            Map<DiagramElementId, NodeLayout> entityLayouts,
            int pairIndex
    ) {
        NodeLayout from = entityLayouts.getOrDefault(
                relationship.fromEntityId(),
                NodeLayout.at(relationship.fromEntityId().value(), ChenLayoutDefaults.START_X, ChenLayoutDefaults.START_Y, 1, 1)
        );
        NodeLayout to = entityLayouts.getOrDefault(
                relationship.toEntityId(),
                NodeLayout.at(relationship.toEntityId().value(), ChenLayoutDefaults.START_X + 250, ChenLayoutDefaults.START_Y, 1, 1)
        );

        DiagramSize relationshipSize = labelSizePolicy.chenRelationshipSize(relationship);
        double x = (centerX(from) + centerX(to)) / 2.0 - relationshipSize.width() / 2.0;
        double y = (centerY(from) + centerY(to)) / 2.0 - relationshipSize.height() / 2.0;

        if (relationship.fromEntityId().equals(relationship.toEntityId())) {
            x = centerX(from) + 190.0;
            y = centerY(from) + 90.0 + pairIndex * 86.0;
        } else if (pairIndex > 0) {
            double dx = centerX(to) - centerX(from);
            double dy = centerY(to) - centerY(from);
            double length = Math.max(1.0, Math.hypot(dx, dy));
            double offset = pairIndex * 86.0;
            x += (-dy / length) * offset;
            y += (dx / length) * offset;
        }

        return new NodeLayout(
                relationship.id(),
                DiagramPoint.of(x, y),
                relationshipSize,
                true,
                false
        );
    }

    private ConnectorLayout relationshipConnector(
            DiagramElementId connectorId,
            DiagramElementId sourceId,
            DiagramElementId targetId,
            NodeLayout sourceNode,
            NodeLayout targetNode,
            DiagramObstacleMap obstacleMap,
            AutoLayoutProfile profile
    ) {
        AnchorSide sourceAnchor = LayoutAnchorResolver.sideFacing(sourceNode, targetNode);
        AnchorSide targetAnchor = LayoutAnchorResolver.sideFacing(targetNode, sourceNode);
        List<BendPoint> bendPoints = List.of();
        return new ConnectorLayout(
                connectorId,
                sourceId,
                targetId,
                sourceAnchor,
                targetAnchor,
                bendPoints.isEmpty() ? ConnectorPathKind.STRAIGHT : ConnectorPathKind.ORTHOGONAL,
                bendPoints,
                ConnectorMarker.NONE,
                ConnectorMarker.NONE,
                MarkerOrientation.AUTO,
                MarkerOrientation.AUTO,
                true
        );
    }

    private NodeLayout moveToFreeSpot(NodeLayout layout, List<NodeLayout> occupied) {
        if (!overlapsAny(layout, occupied)) {
            return layout;
        }
        for (int ring = 1; ring <= 30; ring++) {
            for (int direction = 0; direction < 8; direction++) {
                double angle = direction * Math.PI / 4.0;
                NodeLayout candidate = layout.movedTo(
                        layout.x() + Math.cos(angle) * ring * 36.0,
                        layout.y() + Math.sin(angle) * ring * 36.0);
                if (!overlapsAny(candidate, occupied)) {
                    return candidate;
                }
            }
        }
        return layout;
    }

    private boolean overlapsAny(NodeLayout candidate, List<NodeLayout> occupied) {
        double margin = 16.0;
        for (NodeLayout node : occupied) {
            if (node.elementId().equals(candidate.elementId())) {
                continue;
            }
            boolean overlap = candidate.x() < node.x() + node.width() + margin
                    && node.x() < candidate.x() + candidate.width() + margin
                    && candidate.y() < node.y() + node.height() + margin
                    && node.y() < candidate.y() + candidate.height() + margin;
            if (overlap) {
                return true;
            }
        }
        return false;
    }

    private Map<DiagramElementId, NodeLayout> indexNodes(List<NodeLayout> nodes) {
        Map<DiagramElementId, NodeLayout> index = new LinkedHashMap<>();
        for (NodeLayout node : nodes) {
            index.put(node.elementId(), node);
        }
        return index;
    }

    private String pairKey(RelationshipElement relationship) {
        String a = relationship.fromEntityId().value();
        String b = relationship.toEntityId().value();
        return a.compareTo(b) <= 0 ? a + "::" + b : b + "::" + a;
    }

    private DiagramElementId connectorId(DiagramElementId baseId, String... parts) {
        StringBuilder builder = new StringBuilder("conn_").append(baseId.value());
        for (String part : parts) {
            builder.append('_').append(part.replaceAll("[^A-Za-z0-9_-]", "_"));
        }
        return DiagramElementId.of(builder.toString());
    }

    private double centerX(NodeLayout layout) {
        return layout.x() + layout.width() / 2.0;
    }

    private double centerY(NodeLayout layout) {
        return layout.y() + layout.height() / 2.0;
    }
}
