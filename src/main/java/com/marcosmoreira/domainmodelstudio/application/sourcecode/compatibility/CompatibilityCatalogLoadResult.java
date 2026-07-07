package com.marcosmoreira.domainmodelstudio.application.sourcecode.compatibility;

import java.util.List;

/** Resultado auditable de carga con fallback explícito. */
public record CompatibilityCatalogLoadResult(
        CompatibilityCatalog catalog,
        CompatibilityCatalogLoadSource source,
        String sha256,
        List<String> warnings
) {
    public CompatibilityCatalogLoadResult {
        if (catalog == null) {
            throw new IllegalArgumentException("El catálogo cargado no puede ser nulo.");
        }
        source = source == null ? CompatibilityCatalogLoadSource.EMBEDDED_FALLBACK : source;
        sha256 = normalize(sha256);
        warnings = List.copyOf(warnings == null ? List.of() : warnings);
    }

    public boolean recovered() {
        return source != CompatibilityCatalogLoadSource.ACTIVE_PERSISTED;
    }

    private static String normalize(String value) {
        return value == null ? "" : value.strip().toLowerCase();
    }
}
