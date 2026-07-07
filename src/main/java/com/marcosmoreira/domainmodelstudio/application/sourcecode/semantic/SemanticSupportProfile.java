package com.marcosmoreira.domainmodelstudio.application.sourcecode.semantic;

import com.marcosmoreira.domainmodelstudio.application.sourcecode.SourceLanguage;
import java.util.LinkedHashSet;
import java.util.List;
import java.util.Map;
import java.util.Set;

/** Perfil versionado de lo que DMS realmente comprende de una tecnología. */
public record SemanticSupportProfile(
        String technologyId,
        String displayName,
        SourceLanguage language,
        SourceCodeSemanticSupportLevel supportLevel,
        Set<String> aliases,
        List<SemanticSupportCapability> capabilities,
        String cautionMessage,
        Map<String, String> metadata
) {
    public SemanticSupportProfile {
        technologyId = required(technologyId, "technologyId");
        displayName = normalize(displayName).isBlank() ? technologyId : normalize(displayName);
        language = language == null ? SourceLanguage.UNKNOWN : language;
        supportLevel = supportLevel == null ? SourceCodeSemanticSupportLevel.DETECTED_GENERIC_ONLY : supportLevel;
        LinkedHashSet<String> normalizedAliases = new LinkedHashSet<>();
        normalizedAliases.add(technologyId.toLowerCase());
        if (aliases != null) aliases.stream().map(SemanticSupportProfile::normalize).filter(v -> !v.isBlank()).map(String::toLowerCase).forEach(normalizedAliases::add);
        aliases = Set.copyOf(normalizedAliases);
        capabilities = List.copyOf(capabilities == null ? List.of() : capabilities);
        cautionMessage = normalize(cautionMessage);
        metadata = Map.copyOf(metadata == null ? Map.of() : metadata);
    }
    public boolean matches(String candidate) {
        return aliases.contains(normalize(candidate).toLowerCase());
    }
    public List<SemanticSupportCapability> structuralCapabilities() {
        return capabilities.stream().filter(SemanticSupportCapability::enrichesStructure).toList();
    }
    private static String required(String value, String label) {
        String normalized = normalize(value);
        if (normalized.isBlank()) throw new IllegalArgumentException(label + " no puede estar vacío.");
        return normalized;
    }
    private static String normalize(String value) { return value == null ? "" : value.strip(); }
}
