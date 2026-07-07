package com.marcosmoreira.domainmodelstudio.application.sourcecode.semantic;

import java.util.HashSet;
import java.util.LinkedHashSet;
import java.util.List;
import java.util.Set;

/** Valida colisiones y afirmaciones incoherentes antes de usar un catálogo semántico. */
public final class SemanticSupportCatalogValidator {
    public List<String> validate(SemanticSupportCatalog catalog) {
        LinkedHashSet<String> problems = new LinkedHashSet<>();
        if (catalog == null) return List.of("El catálogo semántico no puede ser nulo.");
        if (catalog.profiles().isEmpty()) problems.add("El catálogo semántico no contiene perfiles.");
        Set<String> ids = new HashSet<>();
        Set<String> aliases = new HashSet<>();
        for (SemanticSupportProfile profile : catalog.profiles()) {
            if (!ids.add(profile.technologyId().toLowerCase())) problems.add("technologyId duplicado: " + profile.technologyId());
            for (String alias : profile.aliases()) if (!aliases.add(alias.toLowerCase())) problems.add("Alias semántico ambiguo: " + alias);
            Set<String> capabilityIds = new HashSet<>();
            for (SemanticSupportCapability capability : profile.capabilities()) {
                if (!capabilityIds.add(capability.id().toLowerCase())) problems.add("Capacidad duplicada en " + profile.technologyId() + ": " + capability.id());
            }
            if (profile.supportLevel() == SourceCodeSemanticSupportLevel.STRUCTURAL_SEMANTICS_SUPPORTED
                    && profile.structuralCapabilities().isEmpty()) {
                problems.add("El perfil " + profile.technologyId() + " declara soporte estructural sin capacidades estructurales.");
            }
        }
        return List.copyOf(problems);
    }
}
