package com.marcosmoreira.domainmodelstudio.application.sourcecode.capability;

import com.marcosmoreira.domainmodelstudio.application.sourcecode.SourceLanguage;
import java.util.Comparator;
import java.util.List;
import java.util.Optional;

/** Fotografía consultable de capacidades de los backends registrados para solicitudes concretas. */
public record SourceCodeParserCapabilityMatrix(List<SourceCodeParserCapability> entries) {
    public SourceCodeParserCapabilityMatrix {
        entries = List.copyOf(entries == null ? List.of() : entries);
    }

    public List<SourceCodeParserCapability> forLanguage(SourceLanguage language) {
        SourceLanguage normalized = language == null ? SourceLanguage.UNKNOWN : language;
        return entries.stream()
                .filter(entry -> entry.requestedVersion().language() == normalized)
                .toList();
    }

    public Optional<SourceCodeParserCapability> bestFor(SourceLanguage language) {
        return forLanguage(language).stream()
                .max(Comparator.comparingInt(entry -> entry.level().priority()));
    }
}
