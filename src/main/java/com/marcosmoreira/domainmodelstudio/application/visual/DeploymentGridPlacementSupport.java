package com.marcosmoreira.domainmodelstudio.application.visual;

import com.marcosmoreira.domainmodelstudio.domain.diagram.DiagramElementId;
import com.marcosmoreira.domainmodelstudio.domain.layout.DiagramPoint;
import java.util.ArrayList;
import java.util.Comparator;
import java.util.LinkedHashMap;
import java.util.List;
import java.util.Map;

/**
 * Rejilla inicial del Despliegue técnico: cada columna respeta el ancho real del nodo más
 * ancho y cada fila su alto real, para que ambientes, redes y servicios no se solapen.
 */
final class DeploymentGridPlacementSupport {

    private static final double START_X = 80.0;
    private static final double START_Y = 64.0;
    private static final double COLUMN_GAP = 80.0;
    private static final double ROW_GAP = 70.0;
    private static final int COLUMNS = 3;

    Map<DiagramElementId, DiagramPoint> positionsFor(List<VisualNodeReference> references) {
        Map<DiagramElementId, DiagramPoint> positions = new LinkedHashMap<>();
        if (references == null || references.isEmpty()) {
            return positions;
        }
        List<VisualNodeReference> ordered = new ArrayList<>(references);
        ordered.sort(Comparator.comparingInt(VisualNodeReference::orderIndex));
        int count = ordered.size();
        int rows = (int) Math.ceil((double) count / COLUMNS);
        double[] columnWidths = new double[COLUMNS];
        double[] rowHeights = new double[rows];
        for (int index = 0; index < count; index++) {
            VisualNodeReference node = ordered.get(index);
            int column = index % COLUMNS;
            int row = index / COLUMNS;
            columnWidths[column] = Math.max(columnWidths[column], node.preferredWidth());
            rowHeights[row] = Math.max(rowHeights[row], node.preferredHeight());
        }
        double[] columnX = new double[COLUMNS];
        for (int column = 1; column < COLUMNS; column++) {
            columnX[column] = columnX[column - 1] + columnWidths[column - 1] + COLUMN_GAP;
        }
        double[] rowY = new double[rows];
        for (int row = 1; row < rows; row++) {
            rowY[row] = rowY[row - 1] + rowHeights[row - 1] + ROW_GAP;
        }
        for (int index = 0; index < count; index++) {
            VisualNodeReference node = ordered.get(index);
            positions.put(node.layoutId(), DiagramPoint.of(
                    START_X + columnX[index % COLUMNS],
                    START_Y + rowY[index / COLUMNS]));
        }
        return positions;
    }
}
