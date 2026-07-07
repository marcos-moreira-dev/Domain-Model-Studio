package com.marcosmoreira.domainmodelstudio.application.visual;

import com.marcosmoreira.domainmodelstudio.domain.umlclass.UmlRelationKind;
import java.util.List;

/** Relación visible después de colapsar módulos o aplicar semantic zoom. */
public record UmlClassProjectedRelation(
        String id,
        UmlClassProjectionEndpoint source,
        UmlClassProjectionEndpoint target,
        UmlRelationKind kind,
        String label,
        List<String> sourceRelationIds
) {
    public UmlClassProjectedRelation {
        id = required(id, "id");
        if (source == null || target == null) {
            throw new IllegalArgumentException("Una relación proyectada necesita ambos extremos");
        }
        kind = kind == null ? UmlRelationKind.ASSOCIATION : kind;
        label = label == null ? "" : label.strip();
        sourceRelationIds = List.copyOf(sourceRelationIds == null ? List.of() : sourceRelationIds);
        if (sourceRelationIds.isEmpty()) {
            throw new IllegalArgumentException("Una relación proyectada debe conservar trazabilidad al modelo UML");
        }
    }

    public boolean aggregated() {
        return sourceRelationIds.size() > 1;
    }

    public boolean usesOriginalConnectorLayout() {
        return !aggregated()
                && source.kind() == UmlClassProjectionEndpointKind.CLASS
                && target.kind() == UmlClassProjectionEndpointKind.CLASS
                && id.equals(sourceRelationIds.get(0));
    }

    private static String required(String value, String label) {
        String normalized = value == null ? "" : value.strip();
        if (normalized.isBlank()) {
            throw new IllegalArgumentException("El " + label + " de relación proyectada no puede estar vacío");
        }
        return normalized;
    }
}
