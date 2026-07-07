package com.marcosmoreira.domainmodelstudio.application.alignment;

import com.marcosmoreira.domainmodelstudio.domain.catalog.DiagramTypeId;
import java.util.Objects;

/** Hallazgo accionable producido por la auditoría profesional del catálogo/runtime. */
public record ProfessionalAlignmentFinding(
        String code,
        DiagramTypeId diagramTypeId,
        ProfessionalAlignmentSeverity severity,
        String message
) {

    public ProfessionalAlignmentFinding {
        code = requireText(code, "code");
        Objects.requireNonNull(diagramTypeId, "diagramTypeId");
        Objects.requireNonNull(severity, "severity");
        message = requireText(message, "message");
    }

    private static String requireText(String value, String fieldName) {
        Objects.requireNonNull(value, fieldName);
        String normalized = value.strip();
        if (normalized.isBlank()) {
            throw new IllegalArgumentException(fieldName + " no puede estar vacío.");
        }
        return normalized;
    }
}
