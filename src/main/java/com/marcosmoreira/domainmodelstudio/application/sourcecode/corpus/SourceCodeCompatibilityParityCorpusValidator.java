package com.marcosmoreira.domainmodelstudio.application.sourcecode.corpus;

import com.marcosmoreira.domainmodelstudio.application.sourcecode.SourceLanguage;
import java.nio.file.Path;
import java.util.ArrayList;
import java.util.EnumSet;
import java.util.HashMap;
import java.util.HashSet;
import java.util.List;
import java.util.Map;
import java.util.Set;

/** Guardas estructurales para que la matriz no se degrade a una lista decorativa de fixtures. */
public final class SourceCodeCompatibilityParityCorpusValidator {

    public List<String> validate(SourceCodeCompatibilityParityCorpus corpus) {
        if (corpus == null) return List.of("El corpus no puede ser nulo.");
        List<String> problems = new ArrayList<>();
        EnumSet<SourceCodeCorpusAxis> axes = EnumSet.noneOf(SourceCodeCorpusAxis.class);
        Map<String, Set<SourceLanguage>> parityLanguages = new HashMap<>();

        for (SourceCodeCorpusCase item : corpus.cases()) {
            axes.add(item.axis());
            validatePath(item, problems);
            validateAxisContract(item, problems);
            if (item.axis() == SourceCodeCorpusAxis.SEMANTIC_PARITY) {
                for (String tag : item.tags()) {
                    if (!"parity".equals(tag)) {
                        parityLanguages.computeIfAbsent(tag, ignored -> new HashSet<>()).add(item.primaryLanguage());
                    }
                }
            }
        }

        for (SourceCodeCorpusAxis required : List.of(
                SourceCodeCorpusAxis.LANGUAGE_VERSION,
                SourceCodeCorpusAxis.FRAMEWORK,
                SourceCodeCorpusAxis.SEMANTIC_PARITY)) {
            if (!axes.contains(required)) problems.add("Falta cobertura del eje " + required + ".");
        }
        if (parityLanguages.values().stream().noneMatch(languages -> languages.size() >= 3)) {
            problems.add("No existe un grupo de paridad semántica cubierto por al menos tres lenguajes.");
        }
        return List.copyOf(problems);
    }

    private static void validatePath(SourceCodeCorpusCase item, List<String> problems) {
        Path path = Path.of(item.fixturePath());
        if (path.isAbsolute() || item.fixturePath().contains("..")) {
            problems.add(item.id() + ": fixturePath debe ser relativo y no escapar del corpus.");
        }
    }

    private static void validateAxisContract(SourceCodeCorpusCase item, List<String> problems) {
        if (item.axis() == SourceCodeCorpusAxis.LANGUAGE_VERSION && item.languageVersion().isBlank()) {
            problems.add(item.id() + ": el caso por versión debe declarar languageVersion.");
        }
        if (item.axis() == SourceCodeCorpusAxis.FRAMEWORK
                && (item.frameworkId().isBlank() || item.frameworkVersion().isBlank())) {
            problems.add(item.id() + ": el caso de framework debe declarar id y versión.");
        }
        if (item.axis() == SourceCodeCorpusAxis.SEMANTIC_PARITY
                && (item.primaryLanguage() == SourceLanguage.UNKNOWN || !item.tags().contains("parity"))) {
            problems.add(item.id() + ": el caso de paridad debe declarar lenguaje y tag parity.");
        }
    }
}
