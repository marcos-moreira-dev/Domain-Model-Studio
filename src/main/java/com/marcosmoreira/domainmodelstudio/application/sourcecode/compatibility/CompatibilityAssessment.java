package com.marcosmoreira.domainmodelstudio.application.sourcecode.compatibility;

import java.util.List;

/** Evaluación agregada de un perfil completo. */
public record CompatibilityAssessment(
        CompatibilityStatus status,
        List<CompatibilityFinding> findings
) {
    public CompatibilityAssessment {
        status = status == null ? CompatibilityStatus.NOT_EVALUATED : status;
        findings = List.copyOf(findings == null ? List.of() : findings);
    }
}
