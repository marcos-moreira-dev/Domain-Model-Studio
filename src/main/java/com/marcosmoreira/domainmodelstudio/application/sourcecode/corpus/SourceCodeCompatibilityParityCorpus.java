package com.marcosmoreira.domainmodelstudio.application.sourcecode.corpus;

import java.util.LinkedHashMap;
import java.util.List;
import java.util.Map;
import java.util.Optional;

/** Corpus oficial versionado para compatibilidad y paridad semántica. */
public record SourceCodeCompatibilityParityCorpus(SourceCodeCorpusMetadata metadata, List<SourceCodeCorpusCase> cases) {
    public SourceCodeCompatibilityParityCorpus {
        if (metadata == null) throw new IllegalArgumentException("metadata no puede ser nulo.");
        cases = List.copyOf(cases == null ? List.of() : cases);
        Map<String, SourceCodeCorpusCase> unique = new LinkedHashMap<>();
        for (SourceCodeCorpusCase item : cases) {
            if (item == null) continue;
            if (unique.putIfAbsent(item.id(), item) != null) {
                throw new IllegalArgumentException("Caso duplicado en corpus: " + item.id());
            }
        }
        cases = List.copyOf(unique.values());
    }

    public Optional<SourceCodeCorpusCase> caseById(String id) {
        String normalized = id == null ? "" : id.strip();
        return cases.stream().filter(item -> item.id().equals(normalized)).findFirst();
    }

    public List<SourceCodeCorpusCase> casesForAxis(SourceCodeCorpusAxis axis) {
        return cases.stream().filter(item -> item.axis() == axis).toList();
    }
}
