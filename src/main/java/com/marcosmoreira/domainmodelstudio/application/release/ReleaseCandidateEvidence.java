package com.marcosmoreira.domainmodelstudio.application.release;

import java.util.Objects;

/** Evidencia concreta requerida por una etapa del release candidate. */
public record ReleaseCandidateEvidence(
        String path,
        ReleaseCandidateEvidenceKind kind,
        String purpose,
        boolean sourceControlled
) {

    public ReleaseCandidateEvidence {
        path = requireText(path, "path");
        kind = Objects.requireNonNull(kind, "kind");
        purpose = requireText(purpose, "purpose");
    }

    public static ReleaseCandidateEvidence script(String path, String purpose) {
        return new ReleaseCandidateEvidence(path, ReleaseCandidateEvidenceKind.SCRIPT, purpose, true);
    }

    public static ReleaseCandidateEvidence document(String path, String purpose) {
        return new ReleaseCandidateEvidence(path, ReleaseCandidateEvidenceKind.DOCUMENT, purpose, true);
    }

    public static ReleaseCandidateEvidence manualReport(String path, String purpose) {
        return new ReleaseCandidateEvidence(path, ReleaseCandidateEvidenceKind.MANUAL_REPORT, purpose, true);
    }

    public static ReleaseCandidateEvidence generatedArtifact(String path, String purpose) {
        return new ReleaseCandidateEvidence(path, ReleaseCandidateEvidenceKind.GENERATED_ARTIFACT, purpose, false);
    }

    public static ReleaseCandidateEvidence generatedLog(String path, String purpose) {
        return new ReleaseCandidateEvidence(path, ReleaseCandidateEvidenceKind.GENERATED_LOG, purpose, false);
    }

    private static String requireText(String value, String name) {
        if (value == null || value.isBlank()) {
            throw new IllegalArgumentException(name + " no puede estar vacio");
        }
        return value.trim();
    }
}
