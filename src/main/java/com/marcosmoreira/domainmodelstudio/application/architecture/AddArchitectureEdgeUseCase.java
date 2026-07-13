package com.marcosmoreira.domainmodelstudio.application.architecture;

import com.marcosmoreira.domainmodelstudio.domain.architecture.*;
import java.util.Objects;

/** Agrega una relación de arquitectura entre dos elementos existentes. */
public final class AddArchitectureEdgeUseCase {
    public ArchitectureDiagramDocument add(ArchitectureDiagramDocument document, String sourceNodeId, String targetNodeId, ArchitectureEdgeKind kind) {
        Objects.requireNonNull(document, "document");
        String source = sourceNodeId == null ? "" : sourceNodeId.strip();
        String target = targetNodeId == null ? "" : targetNodeId.strip();
        if (source.isBlank() || target.isBlank()) {
            throw new IllegalArgumentException("Selecciona explícitamente origen y destino.");
        }
        document.nodeById(source).orElseThrow(() -> new IllegalArgumentException("No existe el elemento origen: " + source));
        document.nodeById(target).orElseThrow(() -> new IllegalArgumentException("No existe el elemento destino: " + target));
        ArchitectureEdgeKind resolvedKind = kind == null ? document.diagramKind().defaultEdgeKind() : kind;
        ArchitectureEdge edge = new ArchitectureEdge(
                ArchitectureDiagramIds.next(resolvedKind.name()),
                source,
                target,
                resolvedKind,
                resolvedKind.displayName(),
                "",
                "");
        return document.withEdge(edge);
    }
}
