package com.marcosmoreira.domainmodelstudio.application.sourcecode.compatibility;

/** Perfil detectado junto con la evaluación de la fotografía activa del catálogo. */
public record SourceCompatibilityProfileReview(
        SourceCompatibilityProfile profile,
        CompatibilityAssessment assessment
) {
    public SourceCompatibilityProfileReview {
        if (profile == null) {
            throw new IllegalArgumentException("El perfil revisado no puede ser nulo.");
        }
        assessment = assessment == null
                ? new CompatibilityAssessment(CompatibilityStatus.NOT_EVALUATED, java.util.List.of())
                : assessment;
    }
}
