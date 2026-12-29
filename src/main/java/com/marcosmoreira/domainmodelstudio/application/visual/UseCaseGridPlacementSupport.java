package com.marcosmoreira.domainmodelstudio.application.visual;

import com.marcosmoreira.domainmodelstudio.domain.diagram.DiagramElementId;
import com.marcosmoreira.domainmodelstudio.domain.layout.DiagramPoint;
import java.util.ArrayList;
import java.util.Comparator;
import java.util.LinkedHashMap;
import java.util.List;
import java.util.Map;

/** Coloca actores, límite y casos de uso en una grilla que se adapta al tamaño real de los óvalos. */
final class UseCaseGridPlacementSupport {

    private static final double LEFT_ACTOR_X = 80.0;
    private static final double BOUNDARY_X = 300.0;
    private static final double BOUNDARY_Y = 64.0;
    private static final double START_X = 390.0;
    private static final double START_Y = 150.0;
    private static final double COLUMN_GAP = 60.0;
    private static final double ROW_GAP = 60.0;
    private static final double ACTOR_GAP = 50.0;
    private static final int MIN_COLUMNS = 2;

    Map<DiagramElementId, DiagramPoint> positionsFor(List<VisualNodeReference> references) {
        Map<DiagramElementId, DiagramPoint> positions = new LinkedHashMap<>();
        if (references == null || references.isEmpty()) {
            return positions;
        }
        List<VisualNodeReference> useCases = new ArrayList<>();
        List<VisualNodeReference> boundaries = new ArrayList<>();
        List<VisualNodeReference> leftActors = new ArrayList<>();
        List<VisualNodeReference> rightActors = new ArrayList<>();
        for (VisualNodeReference node : references.stream()
                .sorted(Comparator.comparingInt(VisualNodeReference::orderIndex)).toList()) {
            int order = Math.max(0, node.orderIndex());
            if (order >= UmlUseCaseAutoLayoutPolicy.RIGHT_ACTOR_BASE) {
                rightActors.add(node);
            } else if (order >= UmlUseCaseAutoLayoutPolicy.USE_CASE_BASE) {
                useCases.add(node);
            } else if (order >= UmlUseCaseAutoLayoutPolicy.SYSTEM_BOUNDARY_BASE) {
                boundaries.add(node);
            } else {
                leftActors.add(node);
            }
        }
        int count = useCases.size();
        int columns = Math.max(MIN_COLUMNS, (int) Math.ceil(Math.sqrt(count)));
        double maxWidth = useCases.stream().mapToDouble(VisualNodeReference::preferredWidth).max().orElse(205.0);
        double maxHeight = useCases.stream().mapToDouble(VisualNodeReference::preferredHeight).max().orElse(86.0);
        int rows = Math.max(1, (int) Math.ceil((double) count / columns));
        for (int index = 0; index < count; index++) {
            // Se llena por columnas y de arriba hacia abajo: el orden semántico se lee en vertical.
            int column = index / rows;
            int row = index % rows;
            positions.put(useCases.get(index).layoutId(), DiagramPoint.of(
                    START_X + column * (maxWidth + COLUMN_GAP),
                    START_Y + row * (maxHeight + ROW_GAP)));
        }
        double gridRight = START_X + columns * maxWidth + (columns - 1) * COLUMN_GAP;
        double actorY = START_Y;
        for (VisualNodeReference actor : leftActors) {
            positions.put(actor.layoutId(), DiagramPoint.of(LEFT_ACTOR_X, actorY));
            actorY += actor.preferredHeight() + ACTOR_GAP;
        }
        actorY = START_Y;
        for (VisualNodeReference actor : rightActors) {
            positions.put(actor.layoutId(), DiagramPoint.of(gridRight + 90.0, actorY));
            actorY += actor.preferredHeight() + ACTOR_GAP;
        }
        for (VisualNodeReference boundary : boundaries) {
            positions.put(boundary.layoutId(), DiagramPoint.of(BOUNDARY_X, BOUNDARY_Y));
        }
        return positions;
    }
}
