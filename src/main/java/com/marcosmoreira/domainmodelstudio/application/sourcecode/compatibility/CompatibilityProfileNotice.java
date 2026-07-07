package com.marcosmoreira.domainmodelstudio.application.sourcecode.compatibility;

/** Aviso con acción sugerida para la revisión previa de perfiles. */
public record CompatibilityProfileNotice(
        String code,
        CompatibilityProfileNoticeSeverity severity,
        String sourceRootId,
        String message,
        String action,
        String reference
) {
    public CompatibilityProfileNotice {
        code = required(code, "code");
        severity = severity == null ? CompatibilityProfileNoticeSeverity.AMBIGUOUS : severity;
        sourceRootId = normalize(sourceRootId);
        message = required(message, "message");
        action = required(action, "action");
        reference = normalize(reference);
    }

    public boolean requiresAttention() {
        return true;
    }

    private static String required(String value, String label) {
        String normalized = normalize(value);
        if (normalized.isBlank()) {
            throw new IllegalArgumentException("El " + label + " del aviso no puede estar vacío.");
        }
        return normalized;
    }

    private static String normalize(String value) {
        return value == null ? "" : value.strip();
    }
}
