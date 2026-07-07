package com.marcosmoreira.domainmodelstudio.application.sourcecode.semantic;

/** Evidencia legible que explica por qué DMS detectó una tecnología o riesgo. */
public record SourceTechnologyEvidence(
        SourceTechnologyEvidenceKind kind,
        String location,
        String detail
) {
    public SourceTechnologyEvidence {
        kind = kind == null ? SourceTechnologyEvidenceKind.BUILD_DESCRIPTOR : kind;
        location = normalize(location);
        detail = normalize(detail);
    }

    private static String normalize(String value) {
        return value == null ? "" : value.strip();
    }
}
