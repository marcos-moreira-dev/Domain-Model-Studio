package com.marcosmoreira.domainmodelstudio.application.sourcecode.compatibility;

/** Punto de entrada estable para obtener la fotografía activa del catálogo. */
public final class LoadSourceCompatibilityCatalogUseCase {
    private final CompatibilityCatalogRepositoryPort repository;

    public LoadSourceCompatibilityCatalogUseCase(CompatibilityCatalogRepositoryPort repository) {
        if (repository == null) {
            throw new IllegalArgumentException("El repositorio de compatibilidad no puede ser nulo.");
        }
        this.repository = repository;
    }

    public CompatibilityCatalogLoadResult load() {
        return repository.load();
    }
}
