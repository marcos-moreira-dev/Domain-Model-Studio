package com.marcosmoreira.domainmodelstudio.application.sourcecode.semantic;

import java.util.Objects;

/** Resuelve plugins ejecutables sin inferir soporte desde mera presencia de una dependencia. */
public final class ResolveSemanticPluginUseCase {
    private final SemanticPluginRegistry registry;

    public ResolveSemanticPluginUseCase(SemanticPluginRegistry registry) {
        this.registry = Objects.requireNonNull(registry, "registry");
    }

    public SemanticPluginResolution resolve(String technologyId) {
        return new SemanticPluginResolution(
                technologyId,
                registry.forTechnology(technologyId),
                registry.metadata().id(),
                registry.metadata().revision());
    }

    public SemanticPluginRegistry registry() {
        return registry;
    }
}
