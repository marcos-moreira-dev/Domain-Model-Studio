package com.marcosmoreira.domainmodelstudio.application.sourcecode;

import java.util.LinkedHashMap;
import java.util.Map;

/** Rasgo semántico de framework, por ejemplo Spring Controller, JPA Entity, Angular Component o futuro Pydantic Model. */
public record ParsedCodeFrameworkFacet(
        String framework,
        String kind,
        Map<String, String> attributes,
        ParsedCodeSourceSpan sourceSpan,
        ParsedCodeConfidence confidence
) {
    public ParsedCodeFrameworkFacet {
        framework = normalize(framework);
        kind = normalize(kind);
        attributes = Map.copyOf(attributes == null ? Map.of() : new LinkedHashMap<>(attributes));
        sourceSpan = sourceSpan == null ? ParsedCodeSourceSpan.none() : sourceSpan;
        confidence = confidence == null ? ParsedCodeConfidence.UNKNOWN : confidence;
    }

    public static ParsedCodeFrameworkFacet of(String framework, String kind) {
        return new ParsedCodeFrameworkFacet(framework, kind, Map.of(), ParsedCodeSourceSpan.none(), ParsedCodeConfidence.UNKNOWN);
    }

    public boolean matches(String expectedFramework, String expectedKind) {
        String frameworkNeedle = normalize(expectedFramework);
        String kindNeedle = normalize(expectedKind);
        return (frameworkNeedle.isBlank() || framework.equalsIgnoreCase(frameworkNeedle))
                && (kindNeedle.isBlank() || kind.equalsIgnoreCase(kindNeedle));
    }

    private static String normalize(String value) {
        return value == null ? "" : value.strip();
    }
}
