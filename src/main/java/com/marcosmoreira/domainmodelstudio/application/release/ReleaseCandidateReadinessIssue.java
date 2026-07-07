package com.marcosmoreira.domainmodelstudio.application.release;

/** Hallazgo de auditoría del cierre local de release candidate. */
public record ReleaseCandidateReadinessIssue(String severity, String path, String message) {
    public ReleaseCandidateReadinessIssue {
        severity = normalize(severity, "severity");
        path = normalize(path, "path");
        message = normalize(message, "message");
    }

    public static ReleaseCandidateReadinessIssue error(String path, String message) {
        return new ReleaseCandidateReadinessIssue("ERROR", path, message);
    }

    public static ReleaseCandidateReadinessIssue warning(String path, String message) {
        return new ReleaseCandidateReadinessIssue("WARNING", path, message);
    }

    private static String normalize(String value, String name) {
        if (value == null || value.isBlank()) {
            throw new IllegalArgumentException(name + " no puede estar vacio");
        }
        return value.trim();
    }
}
