package com.marcosmoreira.domainmodelstudio.application.sourcecode.semantic;

import java.util.LinkedHashSet;
import java.util.List;
import java.util.Set;

/** Comprueba que los plugins ejecutables no prometan capacidades ausentes del catálogo semántico declarativo. */
public final class SemanticPluginCatalogAlignmentValidator {
    public List<String> validate(SemanticPluginRegistry registry, SemanticSupportCatalog catalog) {
        LinkedHashSet<String> problems = new LinkedHashSet<>();
        if (registry == null || catalog == null) return List.of("Registro y catálogo semántico son obligatorios.");
        for (SemanticPluginDescriptor plugin : registry.plugins()) {
            SemanticSupportProfile profile = catalog.resolve(plugin.technologyId()).orElse(null);
            if (profile == null) {
                problems.add("Tecnología de plugin ausente del catálogo: " + plugin.technologyId());
                continue;
            }
            Set<String> capabilityIds = profile.capabilities().stream().map(SemanticSupportCapability::id).collect(java.util.stream.Collectors.toSet());
            for (String capabilityId : plugin.capabilityIds()) {
                if (!capabilityIds.contains(capabilityId)) {
                    problems.add("Capacidad de plugin no declarada en catálogo: " + plugin.pluginId() + " -> " + capabilityId);
                }
            }
            if (plugin.structural() && profile.supportLevel() != SourceCodeSemanticSupportLevel.STRUCTURAL_SEMANTICS_SUPPORTED) {
                problems.add("Plugin estructural desalineado con perfil no estructural: " + plugin.pluginId());
            }
        }
        return List.copyOf(problems);
    }
}
