package com.marcosmoreira.domainmodelstudio.application.visual;

import com.marcosmoreira.domainmodelstudio.domain.diagram.DiagramElementId;
import com.marcosmoreira.domainmodelstudio.domain.layout.DiagramPoint;
import java.util.LinkedHashMap;
import java.util.List;
import java.util.Map;
import java.util.TreeMap;

/**
 * Rejilla inicial de BPMN básico y Flujo operativo sin carriles: cada columna respeta el
 * ancho real de sus tarjetas y cada fila su alto real para que el texto quede en la caja.
 *
 * <p>Los diagramas con carriles conservan su colocación por bandas histórica; por eso este
 * soporte devuelve un mapa vacío cuando detecta nodos de carril.</p>
 */
final class BusinessProcessGridPlacementSupport {

    private static final double START_X = 168.0;
    private static final double START_Y = 122.0;
    private static final double COLUMN_GAP = 56.0;
    private static final double ROW_GAP = 44.0;
    private static final double FALLBACK_COLUMN_WIDTH = 250.0;

    Map<DiagramElementId, DiagramPoint> positionsFor(List<VisualNodeReference> references) {
        Map<DiagramElementId, DiagramPoint> positions = new LinkedHashMap<>();
        if (references == null || references.isEmpty() || references.stream().anyMatch(BusinessProcessGridPlacementSupport::laneBand)) {
            return positions;
        }
        int base = baseOf(references.get(0));
        TreeMap<Integer, VisualNodeReference> bySequence = new TreeMap<>();
        for (VisualNodeReference node : references) {
            int sequence = Math.max(0, node.orderIndex() - base - BusinessProcessAutoLayoutPolicy.NODE_OFFSET);
            bySequence.put(sequence, node);
        }
        int rows = bySequence.lastKey() / BusinessProcessAutoLayoutPolicy.STEPS_PER_ROW + 1;
        double[] columnWidths = new double[BusinessProcessAutoLayoutPolicy.STEPS_PER_ROW];
        double[] rowHeights = new double[rows];
        for (Map.Entry<Integer, VisualNodeReference> entry : bySequence.entrySet()) {
            int column = entry.getKey() % BusinessProcessAutoLayoutPolicy.STEPS_PER_ROW;
            int row = entry.getKey() / BusinessProcessAutoLayoutPolicy.STEPS_PER_ROW;
            columnWidths[column] = Math.max(columnWidths[column], entry.getValue().preferredWidth());
            rowHeights[row] = Math.max(rowHeights[row], entry.getValue().preferredHeight());
        }
        double[] columnX = new double[BusinessProcessAutoLayoutPolicy.STEPS_PER_ROW];
        double cursorX = START_X;
        for (int column = 0; column < columnX.length; column++) {
            columnX[column] = cursorX;
            double width = columnWidths[column] > 0.0 ? columnWidths[column] : FALLBACK_COLUMN_WIDTH;
            cursorX += width + COLUMN_GAP;
        }
        double[] rowY = new double[rows];
        double cursorY = START_Y;
        for (int row = 0; row < rows; row++) {
            rowY[row] = cursorY;
            cursorY += rowHeights[row] + ROW_GAP;
        }
        for (Map.Entry<Integer, VisualNodeReference> entry : bySequence.entrySet()) {
            int column = entry.getKey() % BusinessProcessAutoLayoutPolicy.STEPS_PER_ROW;
            int row = entry.getKey() / BusinessProcessAutoLayoutPolicy.STEPS_PER_ROW;
            positions.put(entry.getValue().layoutId(), DiagramPoint.of(columnX[column], rowY[row]));
        }
        return positions;
    }

    private static boolean laneBand(VisualNodeReference node) {
        int base = baseOf(node);
        int encoded = node.orderIndex() - base;
        return encoded < BusinessProcessAutoLayoutPolicy.NODE_OFFSET;
    }

    private static int baseOf(VisualNodeReference node) {
        return node.orderIndex() >= BusinessProcessAutoLayoutPolicy.OPERATIONAL_BASE
                ? BusinessProcessAutoLayoutPolicy.OPERATIONAL_BASE
                : BusinessProcessAutoLayoutPolicy.BPMN_BASE;
    }
}
