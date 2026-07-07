package com.marcosmoreira.domainmodelstudio.application.sourcecode.semantic;

import com.marcosmoreira.domainmodelstudio.application.sourcecode.SourceLanguage;
import java.util.List;

/** Tecnología o dependencia observada en una raíz fuente concreta. */
public record DetectedSourceTechnology(
        String technologyId,
        String displayName,
        String sourceRootId,
        SourceLanguage language,
        String versionHint,
        boolean potentialStructuralImpact,
        List<SourceTechnologyEvidence> evidence
) {
    public DetectedSourceTechnology {
        technologyId = required(technologyId, "technologyId");
        displayName = normalize(displayName).isBlank() ? technologyId : normalize(displayName);
        sourceRootId = required(sourceRootId, "sourceRootId");
        language = language == null ? SourceLanguage.UNKNOWN : language;
        versionHint = normalize(versionHint);
        evidence = List.copyOf(evidence == null ? List.of() : evidence);
    }

    public String key() {
        return sourceRootId + "::" + technologyId.toLowerCase();
    }

    private static String required(String value, String label) {
        String normalized = normalize(value);
        if (normalized.isBlank()) {
            throw new IllegalArgumentException(label + " no puede estar vacío.");
        }
        return normalized;
    }

    private static String normalize(String value) {
        return value == null ? "" : value.strip();
    }
}
