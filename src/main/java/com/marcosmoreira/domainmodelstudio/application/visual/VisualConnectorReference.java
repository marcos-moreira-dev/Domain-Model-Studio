package com.marcosmoreira.domainmodelstudio.application.visual;

import com.marcosmoreira.domainmodelstudio.domain.diagram.DiagramElementId;
import java.util.Objects;

/** Conector semántico que debe tener ruta visual persistente en el layout. */
public record VisualConnectorReference(
        DiagramElementId layoutId,
        DiagramElementId sourceLayoutId,
        DiagramElementId targetLayoutId,
        String semanticKind
) {
    public VisualConnectorReference(
            DiagramElementId layoutId,
            DiagramElementId sourceLayoutId,
            DiagramElementId targetLayoutId
    ) {
        this(layoutId, sourceLayoutId, targetLayoutId, "");
    }

    public VisualConnectorReference {
        layoutId = Objects.requireNonNull(layoutId, "layoutId");
        sourceLayoutId = Objects.requireNonNull(sourceLayoutId, "sourceLayoutId");
        targetLayoutId = Objects.requireNonNull(targetLayoutId, "targetLayoutId");
        semanticKind = semanticKind == null ? "" : semanticKind.strip();
    }
}
