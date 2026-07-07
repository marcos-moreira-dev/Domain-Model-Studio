package com.marcosmoreira.domainmodelstudio.application.visual;

/** Arista única entre componentes de la condensación DAG. */
public record UmlClassSemanticComponentEdge(String sourceComponentId, String targetComponentId) {
    public UmlClassSemanticComponentEdge {
        sourceComponentId = required(sourceComponentId, "sourceComponentId");
        targetComponentId = required(targetComponentId, "targetComponentId");
        if (sourceComponentId.equals(targetComponentId)) {
            throw new IllegalArgumentException("La condensación no admite auto-aristas entre la misma componente.");
        }
    }

    private static String required(String value, String label) {
        String normalized = value == null ? "" : value.strip();
        if (normalized.isBlank()) throw new IllegalArgumentException(label + " no puede estar vacío.");
        return normalized;
    }
}
