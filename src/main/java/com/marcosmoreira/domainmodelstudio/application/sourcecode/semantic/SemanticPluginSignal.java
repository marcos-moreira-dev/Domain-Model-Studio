package com.marcosmoreira.domainmodelstudio.application.sourcecode.semantic;

import java.util.LinkedHashSet;
import java.util.Set;

/** Señal reconocida por un plugin y evidencia que puede justificar. */
public record SemanticPluginSignal(
        String id,
        SemanticPluginSignalKind kind,
        String description,
        Set<SourceCodeSemanticEvidenceKind> evidenceKinds,
        boolean provenanceRequired
) {
    public SemanticPluginSignal {
        id = required(id, "id");
        kind = kind == null ? SemanticPluginSignalKind.FRAMEWORK_API : kind;
        description = normalize(description);
        evidenceKinds = Set.copyOf(evidenceKinds == null ? Set.of() : new LinkedHashSet<>(evidenceKinds));
        if (evidenceKinds.isEmpty()) {
            throw new IllegalArgumentException("Una señal semántica debe declarar evidencia.");
        }
    }

    private static String required(String value, String label) {
        String normalized = normalize(value);
        if (normalized.isBlank()) throw new IllegalArgumentException(label + " no puede estar vacío.");
        return normalized;
    }

    private static String normalize(String value) {
        return value == null ? "" : value.strip();
    }
}
