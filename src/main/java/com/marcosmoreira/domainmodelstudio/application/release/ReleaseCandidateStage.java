package com.marcosmoreira.domainmodelstudio.application.release;

import java.util.List;
import java.util.Objects;

/** Etapa ordenada del cierre local de release candidate. */
public record ReleaseCandidateStage(
        String code,
        String title,
        List<String> commands,
        List<ReleaseCandidateEvidence> evidence,
        boolean manualGate
) {

    public ReleaseCandidateStage {
        code = requireText(code, "code");
        title = requireText(title, "title");
        commands = List.copyOf(Objects.requireNonNull(commands, "commands"));
        evidence = List.copyOf(Objects.requireNonNull(evidence, "evidence"));
    }

    private static String requireText(String value, String name) {
        if (value == null || value.isBlank()) {
            throw new IllegalArgumentException(name + " no puede estar vacio");
        }
        return value.trim();
    }
}
