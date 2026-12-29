package com.marcosmoreira.domainmodelstudio.application.visual;

import static org.junit.jupiter.api.Assertions.assertFalse;
import static org.junit.jupiter.api.Assertions.assertTrue;

import com.marcosmoreira.domainmodelstudio.domain.diagram.DiagramElementId;
import com.marcosmoreira.domainmodelstudio.domain.layout.DiagramPoint;
import java.util.ArrayList;
import java.util.List;
import java.util.Map;
import org.junit.jupiter.api.Test;

class DeploymentGridPlacementSupportTest {

    @Test
    void wideDeploymentNodesDoNotOverlapWithTheRealColumnWidths() {
        List<VisualNodeReference> references = new ArrayList<>();
        int order = 0;
        references.add(reference("ambiente-1", 570, 350, order++));
        references.add(reference("ambiente-2", 570, 350, order++));
        references.add(reference("cliente", 360, 96, order++));
        references.add(reference("servicio", 360, 96, order++));
        references.add(reference("red", 520, 230, order++));
        references.add(reference("artefacto", 360, 83, order));

        Map<DiagramElementId, DiagramPoint> positions =
                new DeploymentGridPlacementSupport().positionsFor(references);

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
                assertFalse(overlap, "Los nodos " + a.layoutId().value() + " y " + b.layoutId().value()
                        + " no deben solaparse en el despliegue técnico");
            }
        }
        assertTrue(positions.get(references.get(1).layoutId()).x() > 570.0 + 80.0,
                "La segunda columna debe empezar después del ambiente más ancho");
    }

    private static VisualNodeReference reference(String id, double width, double height, int order) {
        return new VisualNodeReference(DiagramElementId.of("architecture-node:" + id), width, height, order);
    }
}
