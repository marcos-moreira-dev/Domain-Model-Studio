package com.marcosmoreira.domainmodelstudio.application.visual;

import com.marcosmoreira.domainmodelstudio.domain.layout.AnchorSide;

/** Decisión explícita de puertos para una relación UML antes del routing final. */
record UmlClassPortAssignment(AnchorSide sourceSide, AnchorSide targetSide, double cost) {
    UmlClassPortAssignment {
        sourceSide = sourceSide == null ? AnchorSide.AUTO : sourceSide;
        targetSide = targetSide == null ? AnchorSide.AUTO : targetSide;
        cost = Double.isFinite(cost) ? Math.max(0.0, cost) : Double.MAX_VALUE;
    }
}
