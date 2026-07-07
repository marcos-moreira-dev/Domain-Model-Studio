package com.marcosmoreira.domainmodelstudio.application.sourcecode.capability;

import com.marcosmoreira.domainmodelstudio.application.sourcecode.SourceLanguage;
import com.marcosmoreira.domainmodelstudio.application.sourcecode.SourceLanguageVersion;
import java.util.List;

/** Evaluación auditable de un backend frente a una versión concreta de lenguaje. */
public record SourceCodeParserCapability(
        SourceCodeParserBackendDescriptor backend,
        SourceLanguageVersion requestedVersion,
        SourceCodeParserCapabilityLevel level,
        String effectiveVersion,
        boolean syntaxVersionEnforced,
        List<String> findings
) {
    public SourceCodeParserCapability {
        if (backend == null) {
            throw new IllegalArgumentException("El backend evaluado no puede ser nulo.");
        }
        requestedVersion = requestedVersion == null
                ? SourceLanguageVersion.flexible(SourceLanguage.UNKNOWN)
                : requestedVersion;
        level = level == null ? SourceCodeParserCapabilityLevel.UNKNOWN : level;
        effectiveVersion = normalize(effectiveVersion);
        findings = List.copyOf(findings == null ? List.of() : findings.stream()
                .filter(value -> value != null && !value.isBlank())
                .map(String::strip)
                .toList());
    }

    public boolean usable() {
        return level == SourceCodeParserCapabilityLevel.FULL
                || level == SourceCodeParserCapabilityLevel.PARTIAL
                || level == SourceCodeParserCapabilityLevel.UNKNOWN;
    }

    /** Un modo estricto no acepta una capacidad cuya fidelidad ni siquiera pudo evaluarse. */
    public boolean usableForRequestedMode() {
        return usable() && !(requestedVersion.strict() && level == SourceCodeParserCapabilityLevel.UNKNOWN);
    }

    public boolean requiresAttention() {
        return level == SourceCodeParserCapabilityLevel.PARTIAL
                || level == SourceCodeParserCapabilityLevel.UNKNOWN;
    }

    public String requestedVersionLabel() {
        return requestedVersion.versionHint().isBlank() ? "sin versión explícita" : requestedVersion.versionHint();
    }

    private static String normalize(String value) {
        return value == null ? "" : value.strip();
    }
}
