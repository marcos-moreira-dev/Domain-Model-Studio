package com.marcosmoreira.domainmodelstudio.application.sourcecode.semantic;

import java.util.LinkedHashMap;
import java.util.Map;

/** Resuelve soporte semántico sin confundirlo con compatibilidad de versiones. */
public final class ResolveSemanticTechnologySupportUseCase {
    private final SemanticSupportCatalog catalog;

    public ResolveSemanticTechnologySupportUseCase(SemanticSupportCatalog catalog) {
        this.catalog = java.util.Objects.requireNonNull(catalog, "catalog");
    }

    public SemanticTechnologySupportResolution resolve(String detectedTechnologyId, boolean potentialStructuralImpact) {
        String detected = normalize(detectedTechnologyId);
        return catalog.resolve(detected).map(profile -> {
            LinkedHashMap<String, String> metadata = new LinkedHashMap<>(profile.metadata());
            metadata.put("catalogId", catalog.metadata().id());
            metadata.put("catalogRevision", catalog.metadata().revision());
            metadata.put("capabilityCount", Integer.toString(profile.capabilities().size()));
            String semantics = profile.structuralCapabilities().stream()
                    .map(SemanticSupportCapability::displayName).distinct().reduce((a, b) -> a + ", " + b).orElse("");
            SourceCodeSemanticTechnologySupport support = new SourceCodeSemanticTechnologySupport(
                    profile.technologyId(), profile.displayName(), profile.supportLevel(), semantics,
                    profile.cautionMessage(), Map.copyOf(metadata));
            return new SemanticTechnologySupportResolution(detected, support, profile, true);
        }).orElseGet(() -> {
            SourceCodeSemanticSupportLevel level = potentialStructuralImpact
                    ? SourceCodeSemanticSupportLevel.UNKNOWN_POTENTIAL_STRUCTURAL_IMPACT
                    : SourceCodeSemanticSupportLevel.DETECTED_GENERIC_ONLY;
            String caution = potentialStructuralImpact
                    ? "La dependencia presenta señales de semántica estructural propia, pero DMS no tiene reglas certificadas para interpretarla."
                    : "DMS continuará con semántica estándar del lenguaje; APIs propias de esta dependencia no están certificadas.";
            SourceCodeSemanticTechnologySupport support = new SourceCodeSemanticTechnologySupport(
                    detected.isBlank() ? "unknown" : detected, detected.isBlank() ? "Desconocida" : detected,
                    level, "Análisis genérico del lenguaje.", caution,
                    Map.of("catalogId", catalog.metadata().id(), "catalogRevision", catalog.metadata().revision()));
            return new SemanticTechnologySupportResolution(detected, support, null, false);
        });
    }

    private static String normalize(String value) { return value == null ? "" : value.strip(); }
}
