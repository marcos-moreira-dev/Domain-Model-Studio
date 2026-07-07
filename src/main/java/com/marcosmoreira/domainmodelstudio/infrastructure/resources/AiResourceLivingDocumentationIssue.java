package com.marcosmoreira.domainmodelstudio.infrastructure.resources;

import java.util.Objects;

/** Hallazgo de coherencia entre catálogo de tipos, gramáticas, ejemplos y recursos IA. */
public record AiResourceLivingDocumentationIssue(String code, String target, String message) {

    public AiResourceLivingDocumentationIssue {
        code = requireText(code, "code");
        target = requireText(target, "target");
        message = requireText(message, "message");
    }

    private static String requireText(String value, String fieldName) {
        Objects.requireNonNull(value, fieldName);
        if (value.isBlank()) {
            throw new IllegalArgumentException(fieldName + " no puede estar vacío.");
        }
        return value.strip();
    }
}
