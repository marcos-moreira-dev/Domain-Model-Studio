package com.marcosmoreira.domainmodelstudio.application.sourcecode.semantic;

import java.util.LinkedHashMap;
import java.util.List;
import java.util.Map;
import java.util.Optional;

/** Catálogo distinto del de compatibilidad: describe comprensión semántica, no compatibilidad de versiones. */
public record SemanticSupportCatalog(
        SemanticSupportCatalogMetadata metadata,
        List<SemanticSupportProfile> profiles
) {
    public SemanticSupportCatalog {
        if (metadata == null) throw new IllegalArgumentException("metadata no puede ser nulo.");
        profiles = List.copyOf(profiles == null ? List.of() : profiles);
    }
    public Optional<SemanticSupportProfile> resolve(String technologyIdOrAlias) {
        return profiles.stream().filter(profile -> profile.matches(technologyIdOrAlias)).findFirst();
    }
    public Map<String, SemanticSupportProfile> byTechnologyId() {
        LinkedHashMap<String, SemanticSupportProfile> result = new LinkedHashMap<>();
        for (SemanticSupportProfile profile : profiles) result.put(profile.technologyId(), profile);
        return Map.copyOf(result);
    }
}
