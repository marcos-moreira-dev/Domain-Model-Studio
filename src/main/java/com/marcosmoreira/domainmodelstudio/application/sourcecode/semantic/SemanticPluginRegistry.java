package com.marcosmoreira.domainmodelstudio.application.sourcecode.semantic;

import java.util.List;
import java.util.Optional;

/** Registro versionado de plugins semánticos; no es el catálogo de compatibilidad ni el catálogo declarativo de soporte. */
public record SemanticPluginRegistry(
        SemanticPluginRegistryMetadata metadata,
        List<SemanticPluginDescriptor> plugins
) {
    public SemanticPluginRegistry {
        if (metadata == null) throw new IllegalArgumentException("metadata no puede ser nulo.");
        plugins = List.copyOf(plugins == null ? List.of() : plugins);
    }

    public Optional<SemanticPluginDescriptor> byPluginId(String pluginId) {
        String expected = normalize(pluginId);
        return plugins.stream().filter(plugin -> plugin.pluginId().equalsIgnoreCase(expected)).findFirst();
    }

    public List<SemanticPluginDescriptor> forTechnology(String technologyId) {
        String expected = normalize(technologyId);
        return plugins.stream().filter(plugin -> plugin.technologyId().equalsIgnoreCase(expected)).toList();
    }

    private static String normalize(String value) {
        return value == null ? "" : value.strip();
    }
}
