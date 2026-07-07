package com.marcosmoreira.domainmodelstudio.application.sourcecode;

import com.marcosmoreira.domainmodelstudio.application.sourcecode.capability.SourceCodeParserCapability;
import com.marcosmoreira.domainmodelstudio.application.sourcecode.capability.SourceCodeParserCapabilityLevel;
import com.marcosmoreira.domainmodelstudio.application.sourcecode.compatibility.CompatibilityEvidence;
import com.marcosmoreira.domainmodelstudio.application.sourcecode.compatibility.CompatibilityProfileMode;
import com.marcosmoreira.domainmodelstudio.application.sourcecode.compatibility.SourceCompatibilityProfile;
import java.util.List;

/**
 * Traza inmutable de cómo una raíz fue interpretada: perfil efectivo, versión solicitada,
 * backend elegido y fidelidad declarada. No depende de JavaFX ni del mapper UML.
 */
public record SourceCodeParserExecutionTrace(
        String sourceRootId,
        String sourceRootDisplayName,
        String profileId,
        CompatibilityProfileMode profileMode,
        SourceLanguage language,
        String requestedVersion,
        String profileEffectiveVersion,
        SourceCodeParserExecutionStatus status,
        String backendId,
        String backendDisplayName,
        SourceCodeParserCapabilityLevel capabilityLevel,
        String parserEffectiveVersion,
        boolean syntaxVersionEnforced,
        List<String> findings,
        List<CompatibilityEvidence> evidence
) {
    public SourceCodeParserExecutionTrace {
        sourceRootId = required(sourceRootId, "sourceRootId");
        sourceRootDisplayName = normalizeOrDefault(sourceRootDisplayName, sourceRootId);
        profileId = normalize(profileId);
        profileMode = profileMode == null ? CompatibilityProfileMode.AUTO : profileMode;
        language = language == null ? SourceLanguage.UNKNOWN : language;
        requestedVersion = normalize(requestedVersion);
        profileEffectiveVersion = normalize(profileEffectiveVersion);
        status = status == null ? SourceCodeParserExecutionStatus.UNAVAILABLE : status;
        backendId = normalize(backendId);
        backendDisplayName = normalize(backendDisplayName);
        capabilityLevel = capabilityLevel == null ? SourceCodeParserCapabilityLevel.UNSUPPORTED : capabilityLevel;
        parserEffectiveVersion = normalize(parserEffectiveVersion);
        findings = List.copyOf(findings == null ? List.of() : findings.stream()
                .filter(value -> value != null && !value.isBlank())
                .map(String::strip)
                .toList());
        evidence = List.copyOf(evidence == null ? List.of() : evidence);
    }

    public static SourceCodeParserExecutionTrace executed(
            SourceRoot root,
            SourceLanguageVersion requestedVersion,
            SourceCompatibilityProfile profile,
            SourceCodeParserCapability capability
    ) {
        return from(root, requestedVersion, profile, capability, SourceCodeParserExecutionStatus.EXECUTED);
    }

    public static SourceCodeParserExecutionTrace rejected(
            SourceRoot root,
            SourceLanguageVersion requestedVersion,
            SourceCompatibilityProfile profile,
            SourceCodeParserCapability capability
    ) {
        return from(root, requestedVersion, profile, capability, SourceCodeParserExecutionStatus.REJECTED);
    }

    public static SourceCodeParserExecutionTrace unavailable(
            SourceRoot root,
            SourceLanguageVersion requestedVersion,
            SourceCompatibilityProfile profile
    ) {
        return new SourceCodeParserExecutionTrace(
                root.id(), root.displayName(), profileId(profile), profileMode(profile),
                requestedVersion.language(), requestedVersion.versionHint(), profileVersion(profile),
                SourceCodeParserExecutionStatus.UNAVAILABLE,
                "", "", SourceCodeParserCapabilityLevel.UNSUPPORTED, "", false,
                List.of("No existe un backend registrado que pueda evaluar esta solicitud."), evidence(profile)
        );
    }

    public boolean degraded() {
        return status != SourceCodeParserExecutionStatus.EXECUTED
                || capabilityLevel == SourceCodeParserCapabilityLevel.PARTIAL
                || capabilityLevel == SourceCodeParserCapabilityLevel.UNKNOWN;
    }

    private static SourceCodeParserExecutionTrace from(
            SourceRoot root,
            SourceLanguageVersion requestedVersion,
            SourceCompatibilityProfile profile,
            SourceCodeParserCapability capability,
            SourceCodeParserExecutionStatus status
    ) {
        if (root == null) {
            throw new IllegalArgumentException("La raíz fuente de la traza no puede ser nula.");
        }
        if (requestedVersion == null) {
            throw new IllegalArgumentException("La versión solicitada de la traza no puede ser nula.");
        }
        if (capability == null) {
            throw new IllegalArgumentException("La capacidad del backend no puede ser nula.");
        }
        return new SourceCodeParserExecutionTrace(
                root.id(), root.displayName(), profileId(profile), profileMode(profile),
                requestedVersion.language(), requestedVersion.versionHint(), profileVersion(profile), status,
                capability.backend().id(), capability.backend().displayName(), capability.level(),
                capability.effectiveVersion(), capability.syntaxVersionEnforced(), capability.findings(), evidence(profile)
        );
    }

    private static String profileId(SourceCompatibilityProfile profile) {
        return profile == null ? "" : profile.id();
    }

    private static CompatibilityProfileMode profileMode(SourceCompatibilityProfile profile) {
        return profile == null ? CompatibilityProfileMode.AUTO : profile.mode();
    }

    private static String profileVersion(SourceCompatibilityProfile profile) {
        return profile == null ? "" : profile.effectiveLanguageVersion()
                .map(SourceLanguageVersion::versionHint)
                .orElse("");
    }

    private static List<CompatibilityEvidence> evidence(SourceCompatibilityProfile profile) {
        if (profile == null) {
            return List.of();
        }
        return profile.primaryLanguageSelection()
                .map(selection -> selection.evidence())
                .orElse(List.of());
    }

    private static String required(String value, String label) {
        String normalized = normalize(value);
        if (normalized.isBlank()) {
            throw new IllegalArgumentException("El " + label + " de la traza no puede estar vacío.");
        }
        return normalized;
    }

    private static String normalizeOrDefault(String value, String fallback) {
        String normalized = normalize(value);
        return normalized.isBlank() ? fallback : normalized;
    }

    private static String normalize(String value) {
        return value == null ? "" : value.strip();
    }
}
