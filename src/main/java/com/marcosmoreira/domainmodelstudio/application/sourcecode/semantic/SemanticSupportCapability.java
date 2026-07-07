package com.marcosmoreira.domainmodelstudio.application.sourcecode.semantic;

import java.util.LinkedHashSet;
import java.util.List;
import java.util.Set;

/** Capacidad semántica concreta y sus límites; evita afirmar soporte total de un framework. */
public record SemanticSupportCapability(
        String id,
        String displayName,
        SemanticCapabilitySupportLevel supportLevel,
        String supportedSemantics,
        Set<SourceCodeSemanticEvidenceKind> evidenceKinds,
        List<String> limitations
) {
    public SemanticSupportCapability {
        id = required(id, "id");
        displayName = normalize(displayName).isBlank() ? id : normalize(displayName);
        supportLevel = supportLevel == null ? SemanticCapabilitySupportLevel.DETECT_ONLY : supportLevel;
        supportedSemantics = normalize(supportedSemantics);
        evidenceKinds = Set.copyOf(evidenceKinds == null ? Set.of() : new LinkedHashSet<>(evidenceKinds));
        limitations = List.copyOf(limitations == null ? List.of() : limitations.stream().map(SemanticSupportCapability::normalize).filter(v -> !v.isBlank()).toList());
    }
    public boolean enrichesStructure() {
        return supportLevel == SemanticCapabilitySupportLevel.SUPPORTED
                || supportLevel == SemanticCapabilitySupportLevel.PARTIAL;
    }
    private static String required(String value, String label) {
        String normalized = normalize(value);
        if (normalized.isBlank()) throw new IllegalArgumentException(label + " no puede estar vacío.");
        return normalized;
    }
    private static String normalize(String value) { return value == null ? "" : value.strip(); }
}
