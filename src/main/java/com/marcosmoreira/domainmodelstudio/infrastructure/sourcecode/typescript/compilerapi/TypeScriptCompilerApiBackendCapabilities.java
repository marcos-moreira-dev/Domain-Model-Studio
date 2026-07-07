package com.marcosmoreira.domainmodelstudio.infrastructure.sourcecode.typescript.compilerapi;

import com.marcosmoreira.domainmodelstudio.application.sourcecode.SourceLanguage;
import com.marcosmoreira.domainmodelstudio.application.sourcecode.SourceLanguageVersion;
import com.marcosmoreira.domainmodelstudio.application.sourcecode.capability.SourceCodeParserBackendDescriptor;
import com.marcosmoreira.domainmodelstudio.application.sourcecode.capability.SourceCodeParserCapability;
import com.marcosmoreira.domainmodelstudio.application.sourcecode.capability.SourceCodeParserCapabilityLevel;
import com.marcosmoreira.domainmodelstudio.application.sourcecode.capability.SourceCodeParserCapabilityRequest;
import java.nio.file.Path;
import java.util.List;
import java.util.Optional;

/** Evalúa honestamente si existe un compiler TypeScript real adecuado para la raíz solicitada. */
final class TypeScriptCompilerApiBackendCapabilities {
    private final TypeScriptCompilerApiRuntimeLocator runtimeLocator;

    TypeScriptCompilerApiBackendCapabilities(TypeScriptCompilerApiRuntimeLocator runtimeLocator) {
        this.runtimeLocator = runtimeLocator;
    }

    SourceCodeParserBackendDescriptor genericDescriptor() {
        return new SourceCodeParserBackendDescriptor(
                "typescript-compiler-api",
                "TypeScript Compiler API",
                "dynamic",
                "Node.js externo",
                SourceLanguage.TYPESCRIPT
        );
    }

    SourceCodeParserCapability assess(SourceCodeParserCapabilityRequest request) {
        SourceCodeParserCapabilityRequest normalized = request == null
                ? SourceCodeParserCapabilityRequest.withoutProjectContext(SourceLanguage.UNKNOWN, null)
                : request;
        SourceLanguageVersion requested = normalized.version() == null
                ? SourceLanguageVersion.flexible(SourceLanguage.TYPESCRIPT)
                : normalized.version();
        if (normalized.language() != SourceLanguage.TYPESCRIPT
                || requested.language() != SourceLanguage.TYPESCRIPT) {
            return new SourceCodeParserCapability(genericDescriptor(), requested,
                    SourceCodeParserCapabilityLevel.UNSUPPORTED, "", false,
                    List.of("Este backend solo interpreta TypeScript/TSX."));
        }

        Path rootPath = normalized.sourceRootOptional().map(root -> root.path()).orElse(null);
        Optional<TypeScriptCompilerApiRuntime> runtime = runtimeLocator.locate(rootPath);
        if (runtime.isEmpty()) {
            return new SourceCodeParserCapability(genericDescriptor(), requested,
                    SourceCodeParserCapabilityLevel.UNSUPPORTED, "", false,
                    List.of("No se encontró Node.js con un módulo 'typescript' resoluble para esta raíz; se requiere fallback."));
        }

        TypeScriptCompilerApiRuntime available = runtime.orElseThrow();
        SourceCodeParserBackendDescriptor descriptor = descriptorFor(available);
        if (!available.executionAllowed()) {
            return new SourceCodeParserCapability(descriptor, requested,
                    SourceCodeParserCapabilityLevel.UNSUPPORTED, available.compilerVersion(), false,
                    List.of("El runtime TypeScript fue localizado, pero su nivel de confianza "
                            + available.trust() + " no permite ejecutarlo."));
        }
        String requestedHint = requested.versionHint();
        if (requestedHint == null || requestedHint.isBlank()) {
            return full(descriptor, requested, available,
                    runtimeFinding(available, "Se usará el Compiler API real descubierto para la raíz."));
        }

        VersionParts requestedParts = VersionParts.parse(requestedHint);
        VersionParts runtimeParts = VersionParts.parse(available.compilerVersion());
        if (!requestedParts.hasMajor() || !runtimeParts.hasMajor()) {
            return new SourceCodeParserCapability(descriptor, requested,
                    SourceCodeParserCapabilityLevel.UNKNOWN, available.compilerVersion(), true,
                    List.of("No se pudo comparar de forma segura la versión solicitada con el compiler descubierto."));
        }
        if (requestedParts.major() != runtimeParts.major()) {
            return new SourceCodeParserCapability(descriptor, requested,
                    SourceCodeParserCapabilityLevel.UNKNOWN, available.compilerVersion(), true,
                    List.of("El compiler descubierto es TypeScript " + available.compilerVersion()
                            + " y no coincide con la línea mayor solicitada " + requestedHint + "."));
        }
        if (requestedParts.hasMinor() && runtimeParts.hasMinor()
                && requestedParts.minor() != runtimeParts.minor()) {
            return new SourceCodeParserCapability(descriptor, requested,
                    SourceCodeParserCapabilityLevel.UNKNOWN, available.compilerVersion(), true,
                    List.of("El compiler descubierto es TypeScript " + available.compilerVersion()
                            + " y no coincide con la línea menor solicitada " + requestedHint + "."));
        }
        if (!requestedParts.hasMinor()) {
            return new SourceCodeParserCapability(descriptor, requested,
                    SourceCodeParserCapabilityLevel.PARTIAL, available.compilerVersion(), true,
                    List.of("La solicitud solo fija la línea mayor; se usará exactamente TypeScript "
                            + available.compilerVersion() + "."));
        }
        return full(descriptor, requested, available,
                runtimeFinding(available,
                        "Compiler API real compatible con la línea solicitada y resuelto para el módulo analizado."));
    }

    private SourceCodeParserCapability full(
            SourceCodeParserBackendDescriptor descriptor,
            SourceLanguageVersion requested,
            TypeScriptCompilerApiRuntime runtime,
            String finding
    ) {
        return new SourceCodeParserCapability(descriptor, requested,
                SourceCodeParserCapabilityLevel.FULL, runtime.compilerVersion(), true, List.of(finding));
    }

    private SourceCodeParserBackendDescriptor descriptorFor(TypeScriptCompilerApiRuntime runtime) {
        return new SourceCodeParserBackendDescriptor(
                "typescript-compiler-api",
                "TypeScript Compiler API",
                runtime.compilerVersion(),
                "Node " + runtime.nodeVersion() + " · " + runtime.origin(),
                SourceLanguage.TYPESCRIPT
        );
    }

    private static String runtimeFinding(TypeScriptCompilerApiRuntime runtime, String prefix) {
        return prefix + " TypeScript " + runtime.compilerVersion()
                + "; origen=" + runtime.origin()
                + "; confianza=" + runtime.trust() + ".";
    }

    private record VersionParts(int major, int minor, boolean hasMajor, boolean hasMinor) {
        static VersionParts parse(String value) {
            String normalized = value == null ? "" : value.strip();
            int index = 0;
            while (index < normalized.length() && !Character.isDigit(normalized.charAt(index))) {
                index++;
            }
            if (index >= normalized.length()) {
                return new VersionParts(-1, -1, false, false);
            }
            int majorStart = index;
            while (index < normalized.length() && Character.isDigit(normalized.charAt(index))) {
                index++;
            }
            try {
                int major = Integer.parseInt(normalized.substring(majorStart, index));
                if (index >= normalized.length() || normalized.charAt(index) != '.') {
                    return new VersionParts(major, -1, true, false);
                }
                index++;
                int minorStart = index;
                while (index < normalized.length() && Character.isDigit(normalized.charAt(index))) {
                    index++;
                }
                if (minorStart == index) {
                    return new VersionParts(major, -1, true, false);
                }
                int minor = Integer.parseInt(normalized.substring(minorStart, index));
                return new VersionParts(major, minor, true, true);
            } catch (NumberFormatException exception) {
                return new VersionParts(-1, -1, false, false);
            }
        }
    }
}
