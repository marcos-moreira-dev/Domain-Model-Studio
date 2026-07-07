package com.marcosmoreira.domainmodelstudio.application.visual;

import com.marcosmoreira.domainmodelstudio.domain.diagram.DiagramElementId;
import java.util.Objects;

/** Nodo semántico que debe tener una caja visual persistente en el layout. */
public record VisualNodeReference(
        DiagramElementId layoutId,
        double preferredWidth,
        double preferredHeight,
        int orderIndex,
        int hierarchyLevel,
        int hierarchySlot,
        double packedX,
        double packedY
) {
    public VisualNodeReference(DiagramElementId layoutId, double preferredWidth, double preferredHeight, int orderIndex) {
        this(layoutId, preferredWidth, preferredHeight, orderIndex, -1, -1, Double.NaN, Double.NaN);
    }

    public VisualNodeReference(
            DiagramElementId layoutId,
            double preferredWidth,
            double preferredHeight,
            int orderIndex,
            int hierarchyLevel,
            int hierarchySlot
    ) {
        this(layoutId, preferredWidth, preferredHeight, orderIndex,
                hierarchyLevel, hierarchySlot, Double.NaN, Double.NaN);
    }

    public VisualNodeReference {
        layoutId = Objects.requireNonNull(layoutId, "layoutId");
        if (!Double.isFinite(preferredWidth) || preferredWidth <= 0.0) {
            throw new IllegalArgumentException("El ancho preferido debe ser positivo.");
        }
        if (!Double.isFinite(preferredHeight) || preferredHeight <= 0.0) {
            throw new IllegalArgumentException("El alto preferido debe ser positivo.");
        }
        orderIndex = Math.max(0, orderIndex);
        if (hierarchyLevel < 0 || hierarchySlot < 0) {
            hierarchyLevel = -1;
            hierarchySlot = -1;
        }
        if (!Double.isFinite(packedX) || !Double.isFinite(packedY) || packedX < 0.0 || packedY < 0.0) {
            packedX = Double.NaN;
            packedY = Double.NaN;
        }
    }

    public boolean hasHierarchyCoordinates() {
        return hierarchyLevel >= 0 && hierarchySlot >= 0;
    }

    public boolean hasPackedCoordinates() {
        return Double.isFinite(packedX) && Double.isFinite(packedY) && packedX >= 0.0 && packedY >= 0.0;
    }
}
