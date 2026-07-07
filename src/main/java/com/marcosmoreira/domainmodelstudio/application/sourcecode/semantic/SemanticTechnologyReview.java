package com.marcosmoreira.domainmodelstudio.application.sourcecode.semantic;

/** Revisión previa de una tecnología detectada contra la cobertura semántica real de DMS. */
public record SemanticTechnologyReview(
        DetectedSourceTechnology detection,
        SemanticTechnologySupportResolution resolution
) {
    public SemanticTechnologyReview {
        if (detection == null || resolution == null) {
            throw new IllegalArgumentException("La revisión semántica requiere detección y resolución.");
        }
    }

    public SourceCodeSemanticSupportLevel supportLevel() {
        return resolution.support().supportLevel();
    }

    public boolean requiresAttention() {
        return supportLevel() == SourceCodeSemanticSupportLevel.UNKNOWN_POTENTIAL_STRUCTURAL_IMPACT;
    }

    public String supportLabel() {
        return switch (supportLevel()) {
            case STRUCTURAL_SEMANTICS_SUPPORTED -> "Semántica estructural soportada";
            case DETECTED_GENERIC_ONLY -> "Análisis genérico del lenguaje";
            case STRUCTURAL_IMPACT_NOT_EXPECTED -> "Sin impacto estructural esperado";
            case UNKNOWN_POTENTIAL_STRUCTURAL_IMPACT -> "Riesgo estructural no soportado";
        };
    }

    public String riskLabel() {
        return switch (supportLevel()) {
            case STRUCTURAL_SEMANTICS_SUPPORTED, STRUCTURAL_IMPACT_NOT_EXPECTED -> "Bajo";
            case DETECTED_GENERIC_ONLY -> "Informativo";
            case UNKNOWN_POTENTIAL_STRUCTURAL_IMPACT -> "Revisar";
        };
    }
}
