package com.marcosmoreira.domainmodelstudio.application.sourcecode.semantic;

import java.util.Optional;

/** Resultado de resolver una tecnología detectada contra el catálogo semántico. */
public record SemanticTechnologySupportResolution(
        String detectedTechnologyId,
        SourceCodeSemanticTechnologySupport support,
        SemanticSupportProfile profile,
        boolean matchedByCatalog
) {
    public Optional<SemanticSupportProfile> matchedProfile() { return Optional.ofNullable(profile); }
}
