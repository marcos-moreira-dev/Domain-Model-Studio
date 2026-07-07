package com.marcosmoreira.domainmodelstudio.application.visual;

import com.marcosmoreira.domainmodelstudio.domain.diagram.DiagramElementId;
import com.marcosmoreira.domainmodelstudio.domain.layout.DiagramPoint;
import java.util.List;
import java.util.Map;

/** Materializa y mide coordenadas packed precomputadas por el plan escalable. */
final class UmlClassPackedPlacementSupport {

    void addPositions(
            Map<DiagramElementId, DiagramPoint> positions,
            double originX,
            double originY,
            List<VisualNodeReference> references
    ) {
        for (VisualNodeReference reference : references == null ? List.<VisualNodeReference>of() : references) {
            if (!reference.hasPackedCoordinates()) continue;
            positions.put(reference.layoutId(), DiagramPoint.of(
                    originX + reference.packedX(),
                    originY + reference.packedY()));
        }
    }

    UmlClassHierarchicalGridSize measure(List<VisualNodeReference> references) {
        double width = 0.0;
        double height = 0.0;
        for (VisualNodeReference reference : references == null ? List.<VisualNodeReference>of() : references) {
            if (!reference.hasPackedCoordinates()) continue;
            width = Math.max(width, reference.packedX() + reference.preferredWidth());
            height = Math.max(height, reference.packedY() + reference.preferredHeight());
        }
        return new UmlClassHierarchicalGridSize(width, height);
    }
}
