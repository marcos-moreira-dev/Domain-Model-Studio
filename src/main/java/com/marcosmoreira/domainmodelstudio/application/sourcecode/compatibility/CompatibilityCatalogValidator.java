package com.marcosmoreira.domainmodelstudio.application.sourcecode.compatibility;

import java.util.ArrayList;
import java.util.HashSet;
import java.util.List;
import java.util.Set;

/** Guard de activación: evita snapshots ambiguos, vacíos o con identidad incoherente. */
public final class CompatibilityCatalogValidator {

    public CompatibilityCatalogValidation validate(CompatibilityCatalog catalog) {
        List<String> errors = new ArrayList<>();
        List<String> warnings = new ArrayList<>();
        if (catalog == null) {
            return new CompatibilityCatalogValidation(List.of("El catálogo candidato es nulo."), List.of());
        }

        validateMetadata(catalog.metadata(), errors, warnings);
        validateRules(catalog.rules(), errors, warnings);
        return new CompatibilityCatalogValidation(errors, warnings);
    }

    private static void validateMetadata(
            CompatibilityCatalogMetadata metadata,
            List<String> errors,
            List<String> warnings
    ) {
        if (metadata == null) {
            errors.add("Falta metadata del catálogo.");
            return;
        }
        if ("unspecified".equals(metadata.id())) {
            errors.add("El catálogo persistible debe declarar un id explícito.");
        }
        if ("unspecified".equals(metadata.revision())) {
            errors.add("El catálogo persistible debe declarar una revisión explícita.");
        }
        if (metadata.verifiedOn() == null) {
            warnings.add("La revisión no declara fecha de verificación.");
        }
    }

    private static void validateRules(
            List<CompatibilityRule> rules,
            List<String> errors,
            List<String> warnings
    ) {
        if (rules == null || rules.isEmpty()) {
            errors.add("El catálogo candidato no contiene reglas.");
            return;
        }
        Set<String> ids = new HashSet<>();
        Set<String> semanticKeys = new HashSet<>();
        for (CompatibilityRule rule : rules) {
            if (rule == null) {
                errors.add("El catálogo contiene una regla nula.");
                continue;
            }
            if (!ids.add(rule.id())) {
                errors.add("Id de regla duplicado: " + rule.id());
            }
            if (rule.subjectTechnology().id().equals(rule.requiredTechnology().id())) {
                errors.add("La regla " + rule.id() + " relaciona una tecnología consigo misma.");
            }
            String semanticKey = semanticKey(rule);
            if (!semanticKeys.add(semanticKey)) {
                errors.add("Regla semánticamente duplicada: " + rule.id());
            }
            if (rule.reference().isBlank()) {
                warnings.add("La regla " + rule.id() + " no declara referencia verificable.");
            }
        }
    }

    private static String semanticKey(CompatibilityRule rule) {
        return String.join("|",
                rule.subjectTechnology().id(),
                rule.subjectVersions().displayExpression(),
                rule.requiredTechnology().id(),
                rule.supportedVersions().displayExpression());
    }
}
