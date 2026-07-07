package com.marcosmoreira.domainmodelstudio.application.sourcecode.semantic;

import java.util.LinkedHashMap;
import java.util.Map;

/** Declaración honesta de soporte semántico para una tecnología detectada. */
public record SourceCodeSemanticTechnologySupport(
        String technologyId,
        String displayName,
        SourceCodeSemanticSupportLevel supportLevel,
        String supportedSemantics,
        String cautionMessage,
        Map<String, String> metadata
) {
    public SourceCodeSemanticTechnologySupport {
        technologyId = required(technologyId, "technologyId");
        displayName = normalize(displayName).isBlank() ? technologyId : normalize(displayName);
        supportLevel = supportLevel == null ? SourceCodeSemanticSupportLevel.DETECTED_GENERIC_ONLY : supportLevel;
        supportedSemantics = normalize(supportedSemantics);
        cautionMessage = normalize(cautionMessage);
        metadata = Map.copyOf(metadata == null ? Map.of() : new LinkedHashMap<>(metadata));
    }

    public boolean hasStructuralSemantics() {
        return supportLevel == SourceCodeSemanticSupportLevel.STRUCTURAL_SEMANTICS_SUPPORTED;
    }

    public boolean requiresCaution() {
        return supportLevel == SourceCodeSemanticSupportLevel.DETECTED_GENERIC_ONLY
                || supportLevel == SourceCodeSemanticSupportLevel.UNKNOWN_POTENTIAL_STRUCTURAL_IMPACT;
    }

    private static String required(String value, String label) {
        String normalized = normalize(value);
        if (normalized.isBlank()) {
            throw new IllegalArgumentException(label + " no puede estar vacío.");
        }
        return normalized;
    }

    private static String normalize(String value) {
        return value == null ? "" : value.strip();
    }
}
