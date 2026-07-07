package com.marcosmoreira.domainmodelstudio.application.sourcecode.compatibility;

import com.marcosmoreira.domainmodelstudio.application.sourcecode.ParsedCodeConfidence;

import java.util.List;
import java.util.Optional;

/** Versiones manual y detectada de una tecnología; la efectiva depende del modo del perfil. */
public record VersionedTechnologySelection(
        CompatibilityTechnology technology,
        String requestedVersion,
        String detectedVersion,
        ParsedCodeConfidence detectionConfidence,
        List<CompatibilityEvidence> evidence
) {
    public VersionedTechnologySelection {
        if (technology == null) {
            throw new IllegalArgumentException("La tecnología versionada no puede ser nula.");
        }
        requestedVersion = normalize(requestedVersion);
        detectedVersion = normalize(detectedVersion);
        detectionConfidence = detectionConfidence == null ? ParsedCodeConfidence.UNKNOWN : detectionConfidence;
        evidence = List.copyOf(evidence == null ? List.of() : evidence);
    }

    public static VersionedTechnologySelection manual(CompatibilityTechnology technology, String version) {
        return new VersionedTechnologySelection(technology, version, "", ParsedCodeConfidence.UNKNOWN, List.of());
    }

    public static VersionedTechnologySelection detected(
            CompatibilityTechnology technology,
            String version,
            ParsedCodeConfidence confidence,
            List<CompatibilityEvidence> evidence
    ) {
        return new VersionedTechnologySelection(technology, "", version, confidence, evidence);
    }

    public Optional<String> effectiveVersion(CompatibilityProfileMode mode) {
        CompatibilityProfileMode normalizedMode = mode == null ? CompatibilityProfileMode.AUTO : mode;
        return switch (normalizedMode) {
            case AUTO -> optional(detectedVersion);
            case MANUAL -> optional(requestedVersion);
            case AUTO_WITH_OVERRIDES -> !requestedVersion.isBlank()
                    ? Optional.of(requestedVersion)
                    : optional(detectedVersion);
        };
    }

    public boolean hasOverride() {
        return !requestedVersion.isBlank();
    }

    private static Optional<String> optional(String value) {
        return value == null || value.isBlank() ? Optional.empty() : Optional.of(value);
    }

    private static String normalize(String value) {
        return value == null ? "" : value.strip();
    }
}
