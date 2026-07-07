package com.marcosmoreira.domainmodelstudio.application.sourcecode.semantic;

import java.util.List;

/** Resultado de resolver los plugins ejecutables de una tecnología detectada. */
public record SemanticPluginResolution(
        String technologyId,
        List<SemanticPluginDescriptor> plugins,
        String registryId,
        String registryRevision
) {
    public SemanticPluginResolution {
        technologyId = technologyId == null ? "" : technologyId.strip();
        plugins = List.copyOf(plugins == null ? List.of() : plugins);
        registryId = registryId == null ? "" : registryId.strip();
        registryRevision = registryRevision == null ? "" : registryRevision.strip();
    }

    public boolean hasExecutablePlugin() {
        return !plugins.isEmpty();
    }
}
