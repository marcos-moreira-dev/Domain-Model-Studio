package com.marcosmoreira.domainmodelstudio.application.sourcecode;

import java.util.Locale;
import java.util.Optional;

/** Modificador neutral compartido por Java, TypeScript y el futuro motor Python. */
public enum ParsedCodeModifier {
    PUBLIC("public"),
    PROTECTED("protected"),
    PRIVATE("private"),
    PACKAGE_PRIVATE("package-private"),
    STATIC("static"),
    FINAL("final"),
    ABSTRACT("abstract"),
    READONLY("readonly"),
    ASYNC("async"),
    OVERRIDE("override"),
    SEALED("sealed"),
    SYNTHETIC("synthetic"),
    GENERATED("generated"),
    OPTIONAL("optional"),
    UNKNOWN("unknown");

    private final String id;

    ParsedCodeModifier(String id) {
        this.id = id;
    }

    public String id() {
        return id;
    }

    public static Optional<ParsedCodeModifier> fromText(String value) {
        String normalized = value == null ? "" : value.strip().toLowerCase(Locale.ROOT).replace('_', '-');
        if (normalized.isBlank()) {
            return Optional.empty();
        }
        for (ParsedCodeModifier modifier : values()) {
            if (modifier.id.equals(normalized) || modifier.name().toLowerCase(Locale.ROOT).replace('_', '-').equals(normalized)) {
                return Optional.of(modifier);
            }
        }
        return Optional.empty();
    }
}
