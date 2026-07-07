package com.marcosmoreira.domainmodelstudio.application.sourcecode.compatibility;

import java.time.LocalDate;
import java.util.ArrayList;
import java.util.List;

/** Política conservadora de actualización: mismo canal e imposibilidad de downgrade temporal silencioso. */
public final class CompatibilityCatalogUpdatePolicy {

    public CompatibilityCatalogUpdatePolicyAssessment assess(
            CompatibilityCatalog current,
            CompatibilityCatalog candidate
    ) {
        List<String> reasons = new ArrayList<>();
        if (candidate == null) {
            return new CompatibilityCatalogUpdatePolicyAssessment(false, List.of("El catálogo candidato es nulo."));
        }
        if (current == null) {
            return new CompatibilityCatalogUpdatePolicyAssessment(true, List.of());
        }

        CompatibilityCatalogMetadata active = current.metadata();
        CompatibilityCatalogMetadata next = candidate.metadata();
        if (!active.id().equals(next.id())) {
            reasons.add("El id del catálogo candidato no coincide con el canal activo: "
                    + next.id() + " != " + active.id() + ".");
        }
        validateVerificationDate(active.verifiedOn(), next.verifiedOn(), reasons);
        return new CompatibilityCatalogUpdatePolicyAssessment(reasons.isEmpty(), reasons);
    }

    private static void validateVerificationDate(LocalDate active, LocalDate candidate, List<String> reasons) {
        if (active == null) {
            return;
        }
        if (candidate == null) {
            reasons.add("La actualización perdería la fecha de verificación del catálogo activo.");
            return;
        }
        if (candidate.isBefore(active)) {
            reasons.add("La actualización retrocede la fecha verificada de " + active + " a " + candidate + ".");
        }
    }
}
