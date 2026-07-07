package com.marcosmoreira.domainmodelstudio.application.sourcecode.compatibility;

import com.marcosmoreira.domainmodelstudio.application.sourcecode.SourceLanguage;
import com.marcosmoreira.domainmodelstudio.application.sourcecode.SourceLanguageVersion;

import java.util.LinkedHashMap;
import java.util.List;
import java.util.Map;
import java.util.Optional;

/** Perfil versionado por módulo/source root para interpretar código sin asumir versiones globales. */
public record SourceCompatibilityProfile(
        String id,
        String moduleId,
        String sourceRootId,
        CompatibilityProfileMode mode,
        List<VersionedTechnologySelection> selections
) {
    public SourceCompatibilityProfile {
        id = required(id, "id");
        moduleId = normalize(moduleId);
        sourceRootId = normalize(sourceRootId);
        mode = mode == null ? CompatibilityProfileMode.AUTO : mode;
        selections = uniqueSelections(selections);
        validatePrimaryLanguage(selections);
        validateAssociatedLanguages(selections);
    }

    public Optional<VersionedTechnologySelection> selection(String technologyId) {
        String normalized = normalize(technologyId);
        return selections.stream()
                .filter(selection -> selection.technology().id().equals(normalized))
                .findFirst();
    }

    public Optional<String> effectiveVersion(String technologyId) {
        return selection(technologyId).flatMap(selection -> selection.effectiveVersion(mode));
    }

    public Optional<VersionedTechnologySelection> primaryLanguageSelection() {
        return selections.stream()
                .filter(selection -> selection.technology().kind() == CompatibilityTechnologyKind.LANGUAGE)
                .findFirst();
    }


    /** Puente temporal hacia el contrato actual de parsers; no vuelve global el perfil. */
    public Optional<SourceLanguageVersion> effectiveLanguageVersion() {
        return primaryLanguageSelection().map(selection -> new SourceLanguageVersion(
                selection.technology().language(),
                selection.effectiveVersion(mode).orElse(""),
                mode == CompatibilityProfileMode.MANUAL
        ));
    }

    public SourceLanguage sourceLanguage() {
        return primaryLanguageSelection()
                .map(selection -> selection.technology().language())
                .orElse(SourceLanguage.UNKNOWN);
    }

    private static List<VersionedTechnologySelection> uniqueSelections(List<VersionedTechnologySelection> values) {
        Map<String, VersionedTechnologySelection> byId = new LinkedHashMap<>();
        for (VersionedTechnologySelection selection : values == null ? List.<VersionedTechnologySelection>of() : values) {
            if (selection == null) {
                continue;
            }
            VersionedTechnologySelection previous = byId.putIfAbsent(selection.technology().id(), selection);
            if (previous != null) {
                throw new IllegalArgumentException("Tecnología duplicada en el perfil: " + selection.technology().id());
            }
        }
        return List.copyOf(byId.values());
    }

    private static void validatePrimaryLanguage(List<VersionedTechnologySelection> selections) {
        long count = selections.stream()
                .filter(selection -> selection.technology().kind() == CompatibilityTechnologyKind.LANGUAGE)
                .count();
        if (count > 1) {
            throw new IllegalArgumentException("Un perfil por módulo/source root solo puede tener un lenguaje primario.");
        }
    }


    private static void validateAssociatedLanguages(List<VersionedTechnologySelection> selections) {
        Optional<SourceLanguage> primary = selections.stream()
                .filter(selection -> selection.technology().kind() == CompatibilityTechnologyKind.LANGUAGE)
                .map(selection -> selection.technology().language())
                .findFirst();
        if (primary.isEmpty() || primary.get() == SourceLanguage.UNKNOWN) {
            return;
        }
        for (VersionedTechnologySelection selection : selections) {
            SourceLanguage associated = selection.technology().language();
            if (associated != SourceLanguage.UNKNOWN && associated != primary.get()) {
                throw new IllegalArgumentException(
                        "La tecnología " + selection.technology().displayName()
                                + " pertenece a " + associated.displayName()
                                + " y no al lenguaje primario " + primary.get().displayName() + "."
                );
            }
        }
    }

    private static String required(String value, String label) {
        String normalized = normalize(value);
        if (normalized.isBlank()) {
            throw new IllegalArgumentException("El " + label + " del perfil no puede estar vacío.");
        }
        return normalized;
    }

    private static String normalize(String value) {
        return value == null ? "" : value.strip();
    }
}
