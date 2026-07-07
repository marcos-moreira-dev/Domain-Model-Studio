package com.marcosmoreira.domainmodelstudio.application.sourcecode.compatibility;

import java.util.List;

/** Decisión previa a la persistencia para evitar reemplazos cruzados o retrocesos silenciosos. */
public record CompatibilityCatalogUpdatePolicyAssessment(boolean allowed, List<String> reasons) {
    public CompatibilityCatalogUpdatePolicyAssessment {
        reasons = List.copyOf(reasons == null ? List.of() : reasons);
    }
}
