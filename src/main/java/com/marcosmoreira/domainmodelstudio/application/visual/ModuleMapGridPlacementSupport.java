package com.marcosmoreira.domainmodelstudio.application.visual;

import com.marcosmoreira.domainmodelstudio.domain.diagram.DiagramElementId;
import com.marcosmoreira.domainmodelstudio.domain.layout.DiagramPoint;
import java.util.LinkedHashMap;
import java.util.List;
import java.util.Map;
import java.util.TreeMap;
import java.util.stream.Collectors;

/** Distribuye módulos administrativos por grupos sin producir una única fila horizontal gigante. */
final class ModuleMapGridPlacementSupport {

    private static final int ORDER_BUCKET = 1000;
    private static final double START_X = 80.0;
    private static final double START_Y = 64.0;
    private static final double CHILD_START_X = 42.0;
    private static final double CHILD_START_Y = 104.0;
    private static final double CHILD_COLUMN_GAP = 238.0;
    private static final double CHILD_ROW_GAP = 124.0;
    private static final int CHILD_COLUMNS = 2;
    private static final double MIN_GROUP_GAP = 620.0;

    Map<DiagramElementId, DiagramPoint> positionsFor(List<VisualNodeReference> references) {
        Map<DiagramElementId, DiagramPoint> positions = new LinkedHashMap<>();
        if (references == null || references.isEmpty()) {
            return positions;
        }
        Map<Integer, List<VisualNodeReference>> groups = references.stream()
                .collect(Collectors.groupingBy(
                        reference -> Math.max(0, reference.orderIndex()) / ORDER_BUCKET,
                        TreeMap::new,
                        Collectors.toList()));
        int columns = Math.max(1, (int) Math.ceil(Math.sqrt(groups.size())));
        int rows = (int) Math.ceil(groups.size() / (double) columns);
        double[] columnWidths = new double[columns];
        double[] rowHeights = new double[Math.max(1, rows)];
        measureGroups(groups, columns, columnWidths, rowHeights);
        placeGroups(positions, groups, columns,
                prefixStarts(columnWidths, START_X), prefixStarts(rowHeights, START_Y));
        return positions;
    }

    private static void measureGroups(Map<Integer, List<VisualNodeReference>> groups, int columns,
                                      double[] columnWidths, double[] rowHeights) {
        int ordinal = 0;
        for (List<VisualNodeReference> group : groups.values()) {
            int column = ordinal % columns;
            int row = ordinal / columns;
            VisualNodeReference root = group.stream()
                    .filter(reference -> reference.orderIndex() % ORDER_BUCKET == 0)
                    .findFirst().orElse(group.getFirst());
            columnWidths[column] = Math.max(columnWidths[column], root.preferredWidth() + 180.0);
            rowHeights[row] = Math.max(rowHeights[row], root.preferredHeight() + 180.0);
            ordinal++;
        }
    }

    private static void placeGroups(Map<DiagramElementId, DiagramPoint> positions,
                                    Map<Integer, List<VisualNodeReference>> groups, int columns,
                                    double[] startsX, double[] startsY) {
        int ordinal = 0;
        for (List<VisualNodeReference> group : groups.values()) {
            double groupX = startsX[ordinal % columns];
            double groupY = startsY[ordinal / columns];
            for (VisualNodeReference node : group) {
                positions.put(node.layoutId(), positionInGroup(node, groupX, groupY));
            }
            ordinal++;
        }
    }

    private static DiagramPoint positionInGroup(VisualNodeReference node, double groupX, double groupY) {
        int localIndex = Math.max(0, node.orderIndex()) % ORDER_BUCKET;
        if (localIndex == 0) {
            return DiagramPoint.of(groupX, groupY);
        }
        int childIndex = localIndex - 1;
        return DiagramPoint.of(
                groupX + CHILD_START_X + childIndex % CHILD_COLUMNS * CHILD_COLUMN_GAP,
                groupY + CHILD_START_Y + childIndex / CHILD_COLUMNS * CHILD_ROW_GAP);
    }

    private static double[] prefixStarts(double[] sizes, double origin) {
        double[] starts = new double[sizes.length];
        double cursor = origin;
        for (int index = 0; index < sizes.length; index++) {
            starts[index] = cursor;
            cursor += Math.max(MIN_GROUP_GAP, sizes[index]);
        }
        return starts;
    }
}
