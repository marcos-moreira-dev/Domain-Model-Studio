package com.marcosmoreira.domainmodelstudio.application.sourcecode.compatibility;

/** Persistencia desacoplada del catálogo activo. La implementación debe conservar atomicidad y fallback. */
public interface CompatibilityCatalogRepositoryPort {
    CompatibilityCatalogLoadResult load();

    CompatibilityCatalogUpdateResult replace(CompatibilityCatalog candidate, String expectedSha256);
}
