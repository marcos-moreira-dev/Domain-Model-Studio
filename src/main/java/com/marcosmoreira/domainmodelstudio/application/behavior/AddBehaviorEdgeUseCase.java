package com.marcosmoreira.domainmodelstudio.application.behavior;

import com.marcosmoreira.domainmodelstudio.domain.behavior.BehaviorDiagramDocument;
import com.marcosmoreira.domainmodelstudio.domain.behavior.BehaviorEdge;
import com.marcosmoreira.domainmodelstudio.domain.behavior.BehaviorEdgeKind;
import java.util.Locale;
import java.util.Objects;

/** Agrega relaciones entre elementos de un diagrama de comportamiento. */
public final class AddBehaviorEdgeUseCase {
    private final BehaviorEdgeEndpointPolicy endpointPolicy = new BehaviorEdgeEndpointPolicy();
    public BehaviorDiagramDocument add(BehaviorDiagramDocument document, String sourceNodeId, String targetNodeId, BehaviorEdgeKind kind) {
        Objects.requireNonNull(document, "document");
        String source = normalize(sourceNodeId);
        String target = normalize(targetNodeId);
        if (source.isBlank() || target.isBlank()) {
            throw new IllegalArgumentException("Selecciona explícitamente origen y destino.");
        }
        BehaviorEdgeKind edgeKind = kind == null ? document.diagramKind().defaultEdgeKind() : kind;
        var sourceNode = document.nodeById(source)
                .orElseThrow(() -> new IllegalArgumentException("No existe el elemento origen: " + source));
        var targetNode = document.nodeById(target)
                .orElseThrow(() -> new IllegalArgumentException("No existe el elemento destino: " + target));
        endpointPolicy.validate(document, sourceNode, targetNode, edgeKind);
        String id = uniqueId(document, edgeKind.name().toLowerCase(Locale.ROOT).replace('_', '-'));
        return document.withEdge(new BehaviorEdge(id, source, target, edgeKind, edgeKind.displayName(), "", ""));
    }

    private String uniqueId(BehaviorDiagramDocument document, String prefix) {
        int index = document.edges().size() + 1;
        String candidate;
        do {
            candidate = prefix + "-" + index++;
            String current = candidate;
            if (document.edges().stream().noneMatch(edge -> edge.id().equals(current))) {
                break;
            }
        } while (true);
        return candidate;
    }

    private String normalize(String value) { return value == null ? "" : value.strip(); }
}
