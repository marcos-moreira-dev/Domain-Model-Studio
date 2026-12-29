package com.marcosmoreira.domainmodelstudio.application.visual;

import static org.junit.jupiter.api.Assertions.assertFalse;
import static org.junit.jupiter.api.Assertions.assertTrue;

import com.marcosmoreira.domainmodelstudio.domain.diagram.DiagramElementId;
import com.marcosmoreira.domainmodelstudio.domain.layout.DiagramPoint;
import java.util.ArrayList;
import java.util.List;
import java.util.Map;
import org.junit.jupiter.api.Test;

class BusinessProcessGridPlacementSupportTest {

    @Test
    void longFlowCardsGetAChromeAwareHeightAndDynamicGridWithoutOverlaps() {
        VisualTextFitPolicy fit = new VisualTextFitPolicy();
        VisualTextFitPolicy.BoxSize base = new VisualTextFitPolicy.BoxSize(210.0, 86.0);
        VisualTextFitPolicy.BoxSize plain = fit.fitCard(base, "Registrar la orden", "sede, fecha, cliente y abono inicial");
        VisualTextFitPolicy.BoxSize behavior = fit.fitBehaviorCard(base, "Registrar la orden", "sede, fecha, cliente y abono inicial");
        assertTrue(behavior.height() > plain.height(),
                "La tarjeta de comportamiento debe incluir símbolo, pista de paso, tipo y espaciados.");

        List<VisualNodeReference> references = new ArrayList<>();
        double[] heights = {129, 144, 159, 144, 144, 174, 159, 174, 144, 129};
        for (int sequence = 0; sequence < heights.length; sequence++) {
            references.add(new VisualNodeReference(
                    DiagramElementId.of("behavior-node:paso-" + sequence), 360.0, heights[sequence],
                    BusinessProcessAutoLayoutPolicy.OPERATIONAL_BASE
                            + BusinessProcessAutoLayoutPolicy.NODE_OFFSET + sequence));
        }

        Map<DiagramElementId, DiagramPoint> positions =
                new BusinessProcessGridPlacementSupport().positionsFor(references);

        for (int first = 0; first < references.size(); first++) {
            for (int second = first + 1; second < references.size(); second++) {
                VisualNodeReference a = references.get(first);
                VisualNodeReference b = references.get(second);
                DiagramPoint pa = positions.get(a.layoutId());
                DiagramPoint pb = positions.get(b.layoutId());
                boolean overlap = pa.x() < pb.x() + b.preferredWidth()
                        && pb.x() < pa.x() + a.preferredWidth()
                        && pa.y() < pb.y() + b.preferredHeight()
                        && pb.y() < pa.y() + a.preferredHeight();
                assertFalse(overlap, "Los pasos " + first + " y " + second + " no deben solaparse ni desbordar su fila");
            }
        }
        DiagramPoint secondColumn = positions.get(references.get(1).layoutId());
        assertTrue(secondColumn.x() >= 168.0 + 360.0,
                "La siguiente columna debe empezar después del ancho real de la tarjeta anterior");
        DiagramPoint secondRow = positions.get(references.get(5).layoutId());
        assertTrue(secondRow.y() >= 122.0 + 159.0 + 40.0,
                "La siguiente fila debe reservar el alto real de la fila anterior");
    }

    @Test
    void laneLayoutsAreLeftToTheExistingLanePolicy() {
        List<VisualNodeReference> references = List.of(
                new VisualNodeReference(DiagramElementId.of("behavior-node:carril"), 640.0, 176.0,
                        BusinessProcessAutoLayoutPolicy.OPERATIONAL_BASE),
                new VisualNodeReference(DiagramElementId.of("behavior-node:paso"), 360.0, 159.0,
                        BusinessProcessAutoLayoutPolicy.OPERATIONAL_BASE
                                + BusinessProcessAutoLayoutPolicy.NODE_OFFSET));

        assertTrue(new BusinessProcessGridPlacementSupport().positionsFor(references).isEmpty(),
                "Los diagramas con carriles conservan su colocación por bandas histórica");
    }
}
