package com.marcosmoreira.domainmodelstudio.application.sourcecode.compatibility;

import java.util.List;

/** Validación estructural previa a persistir o activar un catálogo. */
public record CompatibilityCatalogValidation(List<String> errors, List<String> warnings) {
    public CompatibilityCatalogValidation {
        errors = List.copyOf(errors == null ? List.of() : errors);
        warnings = List.copyOf(warnings == null ? List.of() : warnings);
    }

    public boolean valid() {
        return errors.isEmpty();
    }
}
