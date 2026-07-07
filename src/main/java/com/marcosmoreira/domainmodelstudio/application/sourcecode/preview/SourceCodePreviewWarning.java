package com.marcosmoreira.domainmodelstudio.application.sourcecode.preview;

/** Warning auditable y filtrable mostrado en la revisión previa. */
public record SourceCodePreviewWarning(
        String id,
        SourceCodePreviewWarningSeverity severity,
        SourceCodePreviewWarningCategory category,
        String message,
        String source
) {
    public SourceCodePreviewWarning {
        id = required(id, "id");
        severity = severity == null ? SourceCodePreviewWarningSeverity.WARNING : severity;
        category = category == null ? SourceCodePreviewWarningCategory.SCAN : category;
        message = required(message, "message");
        source = normalize(source);
    }

    public boolean requiresAttention() {
        return severity == SourceCodePreviewWarningSeverity.ACTION_REQUIRED;
    }

    private static String required(String value, String label) {
        String normalized = normalize(value);
        if (normalized.isBlank()) {
            throw new IllegalArgumentException("El " + label + " del warning de preview no puede estar vacío.");
        }
        return normalized;
    }

    private static String normalize(String value) {
        return value == null ? "" : value.strip();
    }
}
