package com.marcosmoreira.domainmodelstudio.application.sourcecode;

import com.marcosmoreira.domainmodelstudio.application.sourcecode.capability.SourceCodeParserCapability;
import com.marcosmoreira.domainmodelstudio.application.sourcecode.capability.SourceCodeParserCapabilityMatrix;
import com.marcosmoreira.domainmodelstudio.application.sourcecode.capability.SourceCodeParserCapabilityRequest;
import com.marcosmoreira.domainmodelstudio.application.sourcecode.capability.SourceCodeParserSelection;
import java.util.ArrayList;
import java.util.Comparator;
import java.util.List;
import java.util.Optional;

/** Registro de adaptadores de parsing con selección consciente de capacidad y versión. */
public final class SourceCodeParserRegistry {
    private final List<SourceCodeParserPort> parsers;

    public SourceCodeParserRegistry(List<SourceCodeParserPort> parsers) {
        this.parsers = List.copyOf(parsers == null ? List.of() : parsers);
    }

    public Optional<SourceCodeParserPort> parserFor(SourceLanguage language, SourceLanguageVersion version) {
        return selectionFor(language, version).map(SourceCodeParserSelection::parser);
    }

    /** Selecciona el backend usable con mayor fidelidad declarada. */
    public Optional<SourceCodeParserSelection> selectionFor(SourceLanguage language, SourceLanguageVersion version) {
        return selectionFor(SourceCodeParserCapabilityRequest.withoutProjectContext(language, version));
    }

    /** Selecciona con contexto de raíz para toolchains instaladas junto al módulo. */
    public Optional<SourceCodeParserSelection> selectionFor(SourceCodeParserCapabilityRequest request) {
        SourceCodeParserCapabilityRequest normalized = normalizeRequest(request);
        return parsers.stream()
                .map(parser -> new SourceCodeParserSelection(parser, parser.capabilityFor(normalized)))
                .filter(selection -> selection.capability().usableForRequestedMode())
                .max(selectionComparator());
    }

    /** Mejor evaluación aunque no sea ejecutable; permite explicar por qué una versión fue rechazada. */
    public Optional<SourceCodeParserCapability> bestCapabilityFor(SourceLanguage language,
                                                                   SourceLanguageVersion version) {
        return bestCapabilityFor(SourceCodeParserCapabilityRequest.withoutProjectContext(language, version));
    }

    public Optional<SourceCodeParserCapability> bestCapabilityFor(SourceCodeParserCapabilityRequest request) {
        SourceCodeParserCapabilityRequest normalized = normalizeRequest(request);
        return parsers.stream()
                .map(parser -> parser.capabilityFor(normalized))
                .filter(capability -> capability.level().priority() > 1
                        || capability.backend().language() == normalized.language())
                .max(Comparator.comparingInt(capability -> capability.level().priority()));
    }

    /** Construye una fotografía para configuración, diagnóstico o tests sin acoplarla a JavaFX. */
    public SourceCodeParserCapabilityMatrix capabilityMatrix(List<SourceLanguageVersion> requests) {
        List<SourceCodeParserCapability> entries = new ArrayList<>();
        for (SourceLanguageVersion request : requests == null ? List.<SourceLanguageVersion>of() : requests) {
            if (request == null) {
                continue;
            }
            for (SourceCodeParserPort parser : parsers) {
                SourceCodeParserCapability capability = parser.capabilityFor(request.language(), request);
                if (capability.level().priority() > 1
                        || capability.backend().language() == request.language()) {
                    entries.add(capability);
                }
            }
        }
        return new SourceCodeParserCapabilityMatrix(entries);
    }

    public List<SourceCodeParserPort> parsers() {
        return parsers;
    }



    private static Comparator<SourceCodeParserSelection> selectionComparator() {
        return Comparator
                .comparingInt((SourceCodeParserSelection selection) -> selection.capability().level().priority())
                .thenComparing(selection -> selection.capability().syntaxVersionEnforced());
    }

    private static SourceCodeParserCapabilityRequest normalizeRequest(SourceCodeParserCapabilityRequest request) {
        if (request == null) {
            return SourceCodeParserCapabilityRequest.withoutProjectContext(SourceLanguage.UNKNOWN, null);
        }
        SourceLanguage language = request.language() == null ? SourceLanguage.UNKNOWN : request.language();
        SourceLanguageVersion version = normalizedVersion(language, request.version());
        return new SourceCodeParserCapabilityRequest(language, version, request.sourceRoot(), request.compatibilityProfile());
    }

    private static SourceLanguageVersion normalizedVersion(SourceLanguage language, SourceLanguageVersion version) {
        return version == null ? SourceLanguageVersion.flexible(language) : version;
    }

}
