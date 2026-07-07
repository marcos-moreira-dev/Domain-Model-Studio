package com.marcosmoreira.domainmodelstudio.infrastructure.sourcecode.typescript.compilerapi;

import com.marcosmoreira.domainmodelstudio.application.sourcecode.ParsedCodeProject;
import com.marcosmoreira.domainmodelstudio.application.sourcecode.ParsedCodeSourceRoot;
import com.marcosmoreira.domainmodelstudio.application.sourcecode.SourceCodeParseRequest;
import com.marcosmoreira.domainmodelstudio.application.sourcecode.SourceCodeParserPort;
import com.marcosmoreira.domainmodelstudio.application.sourcecode.SourceLanguage;
import com.marcosmoreira.domainmodelstudio.application.sourcecode.SourceLanguageVersion;
import com.marcosmoreira.domainmodelstudio.application.sourcecode.capability.SourceCodeParserBackendDescriptor;
import com.marcosmoreira.domainmodelstudio.application.sourcecode.capability.SourceCodeParserCapability;
import com.marcosmoreira.domainmodelstudio.application.sourcecode.capability.SourceCodeParserCapabilityRequest;
import com.marcosmoreira.domainmodelstudio.infrastructure.sourcecode.typescript.TypeScriptCompilerApiSupplementMerger;
import com.marcosmoreira.domainmodelstudio.infrastructure.sourcecode.typescript.TypeScriptSourceCodeParserAdapter;
import java.util.ArrayList;
import java.util.List;

/** Backend primario TypeScript basado en el Compiler API real, con suplemento heurístico explícito. */
public final class TypeScriptCompilerApiSourceCodeParserAdapter implements SourceCodeParserPort {
    private final TypeScriptCompilerApiRuntimeLocator runtimeLocator;
    private final TypeScriptCompilerApiBackendCapabilities capabilities;
    private final TypeScriptCompilerApiAnalyzer analyzer;
    private final TypeScriptCompilerApiSupplementMerger supplementMerger;
    private final TypeScriptSourceCodeParserAdapter heuristicFallback;

    public TypeScriptCompilerApiSourceCodeParserAdapter() {
        this(new DefaultTypeScriptCompilerApiRuntimeLocator(), TypeScriptCompilerApiExecutionPolicy.fromSystem());
    }

    public TypeScriptCompilerApiSourceCodeParserAdapter(TypeScriptCompilerApiRuntimeLocator runtimeLocator) {
        this(runtimeLocator, TypeScriptCompilerApiExecutionPolicy.fromSystem());
    }

    public TypeScriptCompilerApiSourceCodeParserAdapter(
            TypeScriptCompilerApiRuntimeLocator runtimeLocator,
            TypeScriptCompilerApiExecutionPolicy executionPolicy
    ) {
        this(runtimeLocator, executionPolicy, TypeScriptDeclarationCoherenceSettings.fromSystem());
    }

    public TypeScriptCompilerApiSourceCodeParserAdapter(
            TypeScriptCompilerApiRuntimeLocator runtimeLocator,
            TypeScriptCompilerApiExecutionPolicy executionPolicy,
            TypeScriptDeclarationCoherenceSettings declarationCoherence
    ) {
        this(runtimeLocator, executionPolicy, declarationCoherence, TypeScriptIncrementalBuildGraphSettings.fromSystem());
    }

    public TypeScriptCompilerApiSourceCodeParserAdapter(
            TypeScriptCompilerApiRuntimeLocator runtimeLocator,
            TypeScriptCompilerApiExecutionPolicy executionPolicy,
            TypeScriptDeclarationCoherenceSettings declarationCoherence,
            TypeScriptIncrementalBuildGraphSettings incrementalBuildGraph
    ) {
        this(runtimeLocator, executionPolicy, declarationCoherence, incrementalBuildGraph,
                TypeScriptTransitiveInvalidationSettings.fromSystem());
    }

    public TypeScriptCompilerApiSourceCodeParserAdapter(
            TypeScriptCompilerApiRuntimeLocator runtimeLocator,
            TypeScriptCompilerApiExecutionPolicy executionPolicy,
            TypeScriptDeclarationCoherenceSettings declarationCoherence,
            TypeScriptIncrementalBuildGraphSettings incrementalBuildGraph,
            TypeScriptTransitiveInvalidationSettings transitiveInvalidation
    ) {
        if (runtimeLocator == null) {
            throw new IllegalArgumentException("El localizador de runtime TypeScript no puede ser nulo.");
        }
        this.runtimeLocator = runtimeLocator;
        this.capabilities = new TypeScriptCompilerApiBackendCapabilities(runtimeLocator);
        this.analyzer = new TypeScriptCompilerApiAnalyzer(
                executionPolicy, declarationCoherence, incrementalBuildGraph, transitiveInvalidation);
        this.supplementMerger = new TypeScriptCompilerApiSupplementMerger();
        this.heuristicFallback = new TypeScriptSourceCodeParserAdapter();
    }

    @Override
    public boolean supports(SourceLanguage language, SourceLanguageVersion version) {
        return capabilityFor(language, version).usableForRequestedMode();
    }

    @Override
    public SourceCodeParserBackendDescriptor backendDescriptor() {
        return capabilities.genericDescriptor();
    }

    @Override
    public SourceCodeParserCapability capabilityFor(SourceLanguage language, SourceLanguageVersion version) {
        return capabilities.assess(SourceCodeParserCapabilityRequest.withoutProjectContext(language, version));
    }

    @Override
    public SourceCodeParserCapability capabilityFor(SourceCodeParserCapabilityRequest request) {
        return capabilities.assess(request);
    }

    @Override
    public ParsedCodeProject parse(SourceCodeParseRequest request) {
        SourceCodeParserCapability capability = request.parserCapabilityOptional()
                .filter(selected -> "typescript-compiler-api".equals(selected.backend().id()))
                .orElseGet(() -> capabilityFor(new SourceCodeParserCapabilityRequest(
                        SourceLanguage.TYPESCRIPT,
                        request.languageVersion(),
                        request.sourceRoot(),
                        request.compatibilityProfile()
                )));
        if (!capability.usableForRequestedMode()) {
            return unavailable(request, capability);
        }
        return runtimeLocator.locate(request.sourceRoot().path()).map(runtime -> {
            request.progressListener().onProgress("Analizando TypeScript con Compiler API "
                    + runtime.compilerVersion() + "...");
            try {
                ParsedCodeProject primary = analyzer.analyze(runtime, request);
                return supplementMerger.merge(request, primary);
            } catch (RuntimeException exception) {
                return fallbackAfterFailure(request, exception);
            }
        }).orElseGet(() -> fallbackAfterFailure(request,
                new IllegalStateException("El runtime TypeScript dejó de estar disponible antes de ejecutar el análisis.")));
    }


    private ParsedCodeProject fallbackAfterFailure(SourceCodeParseRequest request, RuntimeException failure) {
        SourceCodeParserCapability fallbackCapability = heuristicFallback.capabilityFor(
                SourceLanguage.TYPESCRIPT, request.languageVersion());
        SourceCodeParseRequest fallbackRequest = new SourceCodeParseRequest(
                request.sourceRoot(),
                request.languageVersion(),
                request.files(),
                request.progressListener(),
                request.compatibilityProfile(),
                fallbackCapability
        );
        request.progressListener().onProgress("Compiler API no disponible durante la ejecución; usando fallback heurístico TypeScript...");
        ParsedCodeProject fallback = heuristicFallback.parse(fallbackRequest);
        List<String> warnings = new ArrayList<>();
        warnings.add("TypeScript Compiler API falló durante el análisis; se ejecutó fallback heurístico explícito: "
                + failureSummary(failure));
        warnings.addAll(fallback.warnings());
        return new ParsedCodeProject(
                fallback.projectName(),
                fallback.sourceRoots(),
                fallback.modules(),
                fallback.types(),
                fallback.relations(),
                List.copyOf(warnings)
        );
    }

    private ParsedCodeProject unavailable(SourceCodeParseRequest request, SourceCodeParserCapability capability) {
        String detail = capability.findings().isEmpty() ? "Runtime no disponible." : capability.findings().getFirst();
        return new ParsedCodeProject(
                request.sourceRoot().displayName(),
                List.of(ParsedCodeSourceRoot.from(request.sourceRoot())),
                List.of(), List.of(), List.of(),
                List.of("TypeScript Compiler API no disponible: " + detail)
        );
    }

    private static String failureSummary(Throwable throwable) {
        String prefix = throwable instanceof TypeScriptCompilerApiExecutionException typed
                ? "[" + typed.reason() + "] "
                : "";
        String value = throwable == null ? "" : throwable.getMessage();
        if (value == null || value.isBlank()) {
            value = throwable == null ? "Error desconocido" : throwable.getClass().getSimpleName();
        }
        return prefix + value.replaceAll("\\s+", " ").strip();
    }
}
