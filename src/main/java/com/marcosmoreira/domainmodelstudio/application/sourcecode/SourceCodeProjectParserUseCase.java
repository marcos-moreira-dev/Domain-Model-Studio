package com.marcosmoreira.domainmodelstudio.application.sourcecode;

import com.marcosmoreira.domainmodelstudio.application.sourcecode.capability.SourceCodeParserCapability;
import com.marcosmoreira.domainmodelstudio.application.sourcecode.capability.SourceCodeParserSelection;
import com.marcosmoreira.domainmodelstudio.application.sourcecode.capability.SourceCodeParserCapabilityRequest;
import com.marcosmoreira.domainmodelstudio.application.sourcecode.compatibility.DetectSourceCompatibilityProfilesUseCase;
import com.marcosmoreira.domainmodelstudio.application.sourcecode.compatibility.SourceCompatibilityDetectionResult;
import com.marcosmoreira.domainmodelstudio.application.sourcecode.compatibility.SourceCompatibilityProfile;
import com.marcosmoreira.domainmodelstudio.application.sourcecode.incremental.SourceCodeCachedParse;
import com.marcosmoreira.domainmodelstudio.application.sourcecode.incremental.SourceCodeIncrementalParsingScope;
import com.marcosmoreira.domainmodelstudio.application.sourcecode.incremental.SourceCodeSelectiveCachedParse;
import com.marcosmoreira.domainmodelstudio.application.sourcecode.incremental.SourceWorkspaceManifest;
import com.marcosmoreira.domainmodelstudio.application.sourcecode.incremental.SourceWorkspaceManifestPort;
import com.marcosmoreira.domainmodelstudio.application.sourcecode.incremental.SourceCodeIncrementalParseCachePort;
import com.marcosmoreira.domainmodelstudio.application.sourcecode.traceability.SourceCodeReproducibilityManifest;
import com.marcosmoreira.domainmodelstudio.application.sourcecode.traceability.SourceCodeReproducibilityManifestPort;
import java.util.ArrayList;
import java.util.LinkedHashMap;
import java.util.List;
import java.util.Map;

/**
 * Orquesta autodetección versionada, escaneo, selección de parser por capacidad y normalización
 * del modelo neutral. El contrato legado {@link #parse(SourceCodeImportRequest)} se conserva.
 */
public final class SourceCodeProjectParserUseCase {
    private final SourceDirectoryScannerPort scanner;
    private final SourceCodeParserRegistry parserRegistry;
    private final ParsedCodeProjectNormalizer normalizer;
    private final DetectSourceCompatibilityProfilesUseCase compatibilityDetector;
    private final SourceCodeIncrementalParseCachePort incrementalCache;
    private final SourceCodeReproducibilityManifestPort reproducibilityManifestFactory;
    private final SourceWorkspaceManifestPort workspaceManifestFactory;
    private final ParsedCodeSourceMetricsEnricher sourceMetricsEnricher = new ParsedCodeSourceMetricsEnricher();

    public SourceCodeProjectParserUseCase(
            SourceDirectoryScannerPort scanner,
            SourceCodeParserRegistry parserRegistry,
            ParsedCodeProjectNormalizer normalizer
    ) {
        this(scanner, parserRegistry, normalizer, null, SourceCodeIncrementalParseCachePort.disabled(),
                SourceCodeReproducibilityManifestPort.disabled(), SourceWorkspaceManifestPort.disabled());
    }

    public SourceCodeProjectParserUseCase(
            SourceDirectoryScannerPort scanner,
            SourceCodeParserRegistry parserRegistry,
            ParsedCodeProjectNormalizer normalizer,
            DetectSourceCompatibilityProfilesUseCase compatibilityDetector
    ) {
        this(scanner, parserRegistry, normalizer, compatibilityDetector, SourceCodeIncrementalParseCachePort.disabled(),
                SourceCodeReproducibilityManifestPort.disabled(), SourceWorkspaceManifestPort.disabled());
    }

    public SourceCodeProjectParserUseCase(
            SourceDirectoryScannerPort scanner,
            SourceCodeParserRegistry parserRegistry,
            ParsedCodeProjectNormalizer normalizer,
            DetectSourceCompatibilityProfilesUseCase compatibilityDetector,
            SourceCodeIncrementalParseCachePort incrementalCache
    ) {
        this(scanner, parserRegistry, normalizer, compatibilityDetector, incrementalCache,
                SourceCodeReproducibilityManifestPort.disabled(), SourceWorkspaceManifestPort.disabled());
    }

    public SourceCodeProjectParserUseCase(
            SourceDirectoryScannerPort scanner,
            SourceCodeParserRegistry parserRegistry,
            ParsedCodeProjectNormalizer normalizer,
            DetectSourceCompatibilityProfilesUseCase compatibilityDetector,
            SourceCodeIncrementalParseCachePort incrementalCache,
            SourceCodeReproducibilityManifestPort reproducibilityManifestFactory
    ) {
        this(scanner, parserRegistry, normalizer, compatibilityDetector, incrementalCache,
                reproducibilityManifestFactory, SourceWorkspaceManifestPort.disabled());
    }

    public SourceCodeProjectParserUseCase(
            SourceDirectoryScannerPort scanner,
            SourceCodeParserRegistry parserRegistry,
            ParsedCodeProjectNormalizer normalizer,
            DetectSourceCompatibilityProfilesUseCase compatibilityDetector,
            SourceCodeIncrementalParseCachePort incrementalCache,
            SourceCodeReproducibilityManifestPort reproducibilityManifestFactory,
            SourceWorkspaceManifestPort workspaceManifestFactory
    ) {
        if (scanner == null) {
            throw new IllegalArgumentException("El escáner de código fuente no puede ser nulo.");
        }
        if (parserRegistry == null) {
            throw new IllegalArgumentException("El registro de parsers no puede ser nulo.");
        }
        this.scanner = scanner;
        this.parserRegistry = parserRegistry;
        this.normalizer = normalizer == null ? new ParsedCodeProjectNormalizer() : normalizer;
        this.compatibilityDetector = compatibilityDetector;
        this.incrementalCache = incrementalCache == null
                ? SourceCodeIncrementalParseCachePort.disabled()
                : incrementalCache;
        this.reproducibilityManifestFactory = reproducibilityManifestFactory == null
                ? SourceCodeReproducibilityManifestPort.disabled()
                : reproducibilityManifestFactory;
        this.workspaceManifestFactory = workspaceManifestFactory == null
                ? SourceWorkspaceManifestPort.disabled()
                : workspaceManifestFactory;
    }

    public ParsedCodeProject parse(SourceCodeImportRequest request) {
        return parse(request, SourceCodeImportProgressListener.NONE);
    }

    public ParsedCodeProject parse(SourceCodeImportRequest request, SourceCodeImportProgressListener progressListener) {
        return parseDetailed(request, progressListener).project();
    }

    /** Ejecuta el mismo pipeline real, conservando perfiles y decisiones de backend para diagnóstico/UI futura. */
    public SourceCodeParseOutcome parseDetailed(SourceCodeImportRequest request) {
        return parseDetailed(request, SourceCodeImportProgressListener.NONE);
    }

    public SourceCodeParseOutcome parseDetailed(
            SourceCodeImportRequest request,
            SourceCodeImportProgressListener progressListener
    ) {
        if (request == null) {
            throw new IllegalArgumentException("La solicitud de importación no puede ser nula.");
        }
        SourceCodeImportProgressListener progress = progressListener == null
                ? SourceCodeImportProgressListener.NONE
                : progressListener;

        SourceCompatibilityDetectionResult compatibility = detectCompatibility(request, progress);
        progress.onProgress("Escaneando directorio de código fuente...");
        SourceScanResult scan = scanner.scan(request);
        progress.onProgress("Archivos detectados: " + scan.files().size() + ". Preparando parsers...");

        List<ParsedCodeSourceRoot> roots = scan.sourceRoots().stream()
                .map(ParsedCodeSourceRoot::from)
                .toList();
        List<ParsedCodeModule> modules = new ArrayList<>();
        List<ParsedCodeType> types = new ArrayList<>();
        List<ParsedCodeRelation> relations = new ArrayList<>();
        List<String> warnings = new ArrayList<>();
        addWarningsUnique(warnings, scan.warnings());
        addWarningsUnique(warnings, compatibility.warnings());
        List<SourceCodeParserExecutionTrace> traces = new ArrayList<>();

        for (SourceRoot root : scan.sourceRoots()) {
            parseRoot(scan, root, compatibility, modules, types, relations, warnings, traces, progress);
        }

        List<ParsedCodeType> measuredTypes = sourceMetricsEnricher.enrich(types, scan.files());
        ParsedCodeProject raw = new ParsedCodeProject(
                projectNameFrom(request), roots, modules, measuredTypes, relations, warnings);
        progress.onProgress("Normalizando modelo neutral de código fuente...");
        ParsedCodeProject normalized = normalizer.normalize(raw);
        SourceCodeReproducibilityManifest reproducibilityManifest = reproducibilityManifestFactory.create(
                scan, compatibility.profiles(), traces, normalized);
        SourceWorkspaceManifest workspaceManifest = workspaceManifestFactory.create(scan);
        return new SourceCodeParseOutcome(
                normalized,
                compatibility.profiles(),
                traces,
                compatibility.warnings(),
                reproducibilityManifest,
                scan,
                workspaceManifest
        );
    }

    private SourceCompatibilityDetectionResult detectCompatibility(
            SourceCodeImportRequest request,
            SourceCodeImportProgressListener progress
    ) {
        if (compatibilityDetector == null) {
            return new SourceCompatibilityDetectionResult(request.projectRoot(), List.of(), List.of());
        }
        progress.onProgress("Detectando perfiles de lenguaje y framework por módulo...");
        try {
            return compatibilityDetector.detect(request);
        } catch (RuntimeException exception) {
            String detail = exception.getMessage() == null || exception.getMessage().isBlank()
                    ? exception.getClass().getSimpleName()
                    : exception.getMessage().strip();
            return new SourceCompatibilityDetectionResult(
                    request.projectRoot(),
                    List.of(),
                    List.of("No se pudo autodetectar el perfil versionado; se continuará con las versiones de las raíces fuente. "
                            + detail)
            );
        }
    }

    private String projectNameFrom(SourceCodeImportRequest request) {
        return request.projectRoot().getFileName() == null
                ? "Proyecto de código fuente"
                : request.projectRoot().getFileName().toString();
    }

    private void parseRoot(
            SourceScanResult scan,
            SourceRoot root,
            SourceCompatibilityDetectionResult compatibility,
            List<ParsedCodeModule> modules,
            List<ParsedCodeType> types,
            List<ParsedCodeRelation> relations,
            List<String> warnings,
            List<SourceCodeParserExecutionTrace> traces,
            SourceCodeImportProgressListener progress
    ) {
        Map<SourceLanguage, List<SourceFileCandidate>> filesByLanguage = filesByLanguage(scan.filesForRoot(root.id()));
        for (Map.Entry<SourceLanguage, List<SourceFileCandidate>> entry : filesByLanguage.entrySet()) {
            SourceLanguage language = entry.getKey();
            SourceCompatibilityProfile profile = profileFor(compatibility, root, language);
            SourceLanguageVersion version = versionFor(root, language, profile);

            SourceCodeParserCapabilityRequest capabilityRequest = new SourceCodeParserCapabilityRequest(
                    language, version, root, profile);
            parserRegistry.selectionFor(capabilityRequest).ifPresentOrElse(selection -> {
                appendCapabilityWarning(selection, root, warnings);
                traces.add(SourceCodeParserExecutionTrace.executed(root, version, profile, selection.capability()));
                progress.onProgress("Parseando " + entry.getValue().size() + " archivos " + language.displayName()
                        + " en " + root.displayName() + "...");
                SourceCodeParseRequest parseRequest = new SourceCodeParseRequest(
                        root,
                        version,
                        entry.getValue(),
                        progress,
                        profile,
                        selection.capability()
                );
                SourceCodeSelectiveCachedParse cachedParse = selectiveParse(selection, parseRequest);
                if (cachedParse.reusedFiles() > 0) {
                    progress.onProgress("Reutilizando análisis de " + cachedParse.reusedFiles() + " archivos "
                            + language.displayName() + " sin cambios en " + root.displayName() + "...");
                }
                ParsedCodeProject partial = cachedParse.project();
                modules.addAll(partial.modules());
                types.addAll(partial.types());
                relations.addAll(partial.relations());
                addWarningsUnique(warnings, partial.warnings());
            }, () -> traceAndWarnUnavailableParser(capabilityRequest, root, profile, warnings, traces));
        }
    }

    private SourceCodeSelectiveCachedParse selectiveParse(
            SourceCodeParserSelection selection,
            SourceCodeParseRequest parseRequest
    ) {
        if (selection.parser().incrementalParsingScope() == SourceCodeIncrementalParsingScope.FILE) {
            return incrementalCache.getOrComputeFiles(
                    parseRequest, selection.capability(), selection.parser()::parse);
        }
        SourceCodeCachedParse cached = incrementalCache.getOrCompute(
                parseRequest, selection.capability(), () -> selection.parser().parse(parseRequest));
        return SourceCodeSelectiveCachedParse.partition(cached, parseRequest.files().size());
    }

    private SourceCompatibilityProfile profileFor(
            SourceCompatibilityDetectionResult compatibility,
            SourceRoot root,
            SourceLanguage language
    ) {
        return compatibility.profileForSourceRoot(root.id())
                .filter(profile -> profile.sourceLanguage() == language)
                .orElse(null);
    }

    private static void appendCapabilityWarning(
            SourceCodeParserSelection selection,
            SourceRoot root,
            List<String> warnings
    ) {
        SourceCodeParserCapability capability = selection.capability();
        if (!capability.requiresAttention()) {
            return;
        }
        String version = capability.requestedVersionLabel();
        String detail = capability.findings().isEmpty() ? "" : " " + capability.findings().getFirst();
        addWarningUnique(warnings, "Análisis " + capability.level().name().toLowerCase() + " de "
                + capability.requestedVersion().language().displayName() + " (" + version + ") con "
                + capability.backend().displayName() + " en " + root.displayName() + "." + detail);
    }

    private void traceAndWarnUnavailableParser(
            SourceCodeParserCapabilityRequest capabilityRequest,
            SourceRoot root,
            SourceCompatibilityProfile profile,
            List<String> warnings,
            List<SourceCodeParserExecutionTrace> traces
    ) {
        SourceLanguage language = capabilityRequest.language();
        SourceLanguageVersion version = capabilityRequest.version();
        parserRegistry.bestCapabilityFor(capabilityRequest).ifPresentOrElse(capability -> {
            traces.add(SourceCodeParserExecutionTrace.rejected(root, version, profile, capability));
            String detail = capability.findings().isEmpty() ? "" : " " + capability.findings().getFirst();
            addWarningUnique(warnings, "El backend " + capability.backend().displayName() + " no puede atender "
                    + language.displayName() + " "
                    + (version.versionHint().isBlank() ? "sin versión explícita" : version.versionHint())
                    + " en " + root.displayName() + " [" + capability.level().name() + "]." + detail);
        }, () -> {
            traces.add(SourceCodeParserExecutionTrace.unavailable(root, version, profile));
            addWarningUnique(warnings, "No hay parser registrado para " + language.displayName()
                    + " en la raíz " + root.displayName() + ".");
        });
    }

    private Map<SourceLanguage, List<SourceFileCandidate>> filesByLanguage(List<SourceFileCandidate> files) {
        Map<SourceLanguage, List<SourceFileCandidate>> grouped = new LinkedHashMap<>();
        for (SourceFileCandidate file : files) {
            if (file.language() == SourceLanguage.UNKNOWN) {
                continue;
            }
            grouped.computeIfAbsent(file.language(), ignored -> new ArrayList<>()).add(file);
        }
        return grouped;
    }

    private SourceLanguageVersion versionFor(
            SourceRoot root,
            SourceLanguage language,
            SourceCompatibilityProfile profile
    ) {
        if (profile != null && profile.sourceLanguage() == language) {
            SourceLanguageVersion profiled = profile.effectiveLanguageVersion().orElse(null);
            if (profiled != null && !profiled.versionHint().isBlank()) {
                return profiled;
            }
        }
        return root.languageVersions().stream()
                .filter(version -> version.language() == language)
                .findFirst()
                .orElseGet(() -> SourceLanguageVersion.flexible(language));
    }

    private static void addWarningsUnique(List<String> target, List<String> candidates) {
        for (String warning : candidates == null ? List.<String>of() : candidates) {
            addWarningUnique(target, warning);
        }
    }

    private static void addWarningUnique(List<String> target, String warning) {
        String normalized = warning == null ? "" : warning.strip();
        if (!normalized.isBlank() && !target.contains(normalized)) {
            target.add(normalized);
        }
    }
}
