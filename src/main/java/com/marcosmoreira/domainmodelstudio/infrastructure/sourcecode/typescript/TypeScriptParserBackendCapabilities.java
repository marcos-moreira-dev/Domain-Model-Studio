package com.marcosmoreira.domainmodelstudio.infrastructure.sourcecode.typescript;

import com.marcosmoreira.domainmodelstudio.application.sourcecode.SourceLanguage;
import com.marcosmoreira.domainmodelstudio.application.sourcecode.SourceLanguageVersion;
import com.marcosmoreira.domainmodelstudio.application.sourcecode.capability.SourceCodeParserBackendDescriptor;
import com.marcosmoreira.domainmodelstudio.application.sourcecode.capability.SourceCodeParserCapability;
import com.marcosmoreira.domainmodelstudio.application.sourcecode.capability.SourceCodeParserCapabilityLevel;
import java.util.List;
import java.util.OptionalInt;

/** Capacidad honesta del extractor léxico-semántico TypeScript actual. */
final class TypeScriptParserBackendCapabilities {
    private static final int MIN_REVIEWED_MAJOR = 4;
    private static final int MAX_REVIEWED_MAJOR = 6;

    SourceCodeParserBackendDescriptor descriptor() {
        return new SourceCodeParserBackendDescriptor(
                "typescript-lexical-semantic",
                "TypeScript lexical/semantic extractor",
                "2",
                "JVM " + System.getProperty("java.version", ""),
                SourceLanguage.TYPESCRIPT
        );
    }

    SourceCodeParserCapability assess(SourceLanguage language, SourceLanguageVersion version) {
        SourceLanguageVersion requested = version == null
                ? SourceLanguageVersion.flexible(SourceLanguage.TYPESCRIPT)
                : version;
        if (language != SourceLanguage.TYPESCRIPT || requested.language() != SourceLanguage.TYPESCRIPT) {
            return new SourceCodeParserCapability(descriptor(), requested,
                    SourceCodeParserCapabilityLevel.UNSUPPORTED, "", false,
                    List.of("Este backend solo interpreta TypeScript/TSX."));
        }
        if (requested.versionHint().isBlank()) {
            return partial(requested, "",
                    "El extractor cubre un subconjunto estructural y no ejecuta el TypeScript Compiler API.");
        }
        OptionalInt major = parseMajor(requested.versionHint());
        if (major.isEmpty()) {
            return new SourceCodeParserCapability(descriptor(), requested,
                    SourceCodeParserCapabilityLevel.UNKNOWN, "", false,
                    List.of("No se pudo normalizar la versión TypeScript solicitada."));
        }
        int value = major.getAsInt();
        if (value < MIN_REVIEWED_MAJOR || value > MAX_REVIEWED_MAJOR) {
            return new SourceCodeParserCapability(descriptor(), requested,
                    SourceCodeParserCapabilityLevel.UNKNOWN, Integer.toString(value), false,
                    List.of("La sintaxis de TypeScript " + requested.versionHint()
                            + " no está dentro del rango revisado del extractor actual ("
                            + MIN_REVIEWED_MAJOR + "-" + MAX_REVIEWED_MAJOR + ")."));
        }
        return partial(requested, requested.versionHint(),
                "La versión se registra como contexto, pero este backend no impone la gramática exacta del compilador TypeScript.");
    }

    private SourceCodeParserCapability partial(SourceLanguageVersion requested, String effective, String finding) {
        return new SourceCodeParserCapability(descriptor(), requested,
                SourceCodeParserCapabilityLevel.PARTIAL, effective, false, List.of(finding));
    }

    private static OptionalInt parseMajor(String hint) {
        String normalized = hint == null ? "" : hint.strip();
        int index = 0;
        while (index < normalized.length() && !Character.isDigit(normalized.charAt(index))) {
            index++;
        }
        int start = index;
        while (index < normalized.length() && Character.isDigit(normalized.charAt(index))) {
            index++;
        }
        if (start == index) {
            return OptionalInt.empty();
        }
        try {
            return OptionalInt.of(Integer.parseInt(normalized.substring(start, index)));
        } catch (NumberFormatException exception) {
            return OptionalInt.empty();
        }
    }
}
