package com.marcosmoreira.domainmodelstudio.application.sourcecode;

import com.marcosmoreira.domainmodelstudio.application.sourcecode.compatibility.CompatibilityCatalog;
import com.marcosmoreira.domainmodelstudio.application.sourcecode.compatibility.CompatibilityCatalogLoadResult;
import com.marcosmoreira.domainmodelstudio.application.sourcecode.compatibility.CompatibilityCatalogLoadSource;
import com.marcosmoreira.domainmodelstudio.application.sourcecode.compatibility.CompatibilityProfileNotice;
import com.marcosmoreira.domainmodelstudio.application.sourcecode.compatibility.CompatibilityProfileNoticeFactory;
import com.marcosmoreira.domainmodelstudio.application.sourcecode.compatibility.DefaultSourceCompatibilityCatalog;
import com.marcosmoreira.domainmodelstudio.application.sourcecode.compatibility.DetectSourceCompatibilityProfilesUseCase;
import com.marcosmoreira.domainmodelstudio.application.sourcecode.compatibility.LoadSourceCompatibilityCatalogUseCase;
import com.marcosmoreira.domainmodelstudio.application.sourcecode.compatibility.SourceCompatibilityDetectionResult;
import com.marcosmoreira.domainmodelstudio.application.sourcecode.compatibility.SourceCompatibilityProfileReview;
import com.marcosmoreira.domainmodelstudio.application.sourcecode.preview.SourceCodePreviewAnalysis;
import com.marcosmoreira.domainmodelstudio.application.sourcecode.preview.SourceCodePreviewWarning;
import com.marcosmoreira.domainmodelstudio.application.sourcecode.preview.SourceCodePreviewWarningFactory;
import com.marcosmoreira.domainmodelstudio.application.sourcecode.preview.SourceCodePreviewWarningCategory;
import com.marcosmoreira.domainmodelstudio.application.sourcecode.preview.SourceCodePreviewWarningSeverity;
import com.marcosmoreira.domainmodelstudio.application.sourcecode.preview.SourceCodePreviewAnalysisPolicy;
import com.marcosmoreira.domainmodelstudio.application.sourcecode.preview.SourceCodeRelationReviewFactory;
import com.marcosmoreira.domainmodelstudio.application.sourcecode.semantic.ReviewSemanticTechnologiesUseCase;
import com.marcosmoreira.domainmodelstudio.application.sourcecode.semantic.SemanticTechnologyReviewResult;

import java.util.ArrayList;
import java.util.EnumMap;
import java.util.List;
import java.util.Map;
import java.util.Objects;

/** Genera un resumen previo con perfiles, soporte semántico, confianza y relaciones revisables. */
public final class PreviewSourceCodeImportUseCase {

    private final SourceDirectoryScannerPort scanner;
    private final DetectSourceCompatibilityProfilesUseCase compatibilityDetector;
    private final LoadSourceCompatibilityCatalogUseCase catalogLoader;
    private final CompatibilityProfileNoticeFactory noticeFactory;
    private final ReviewSemanticTechnologiesUseCase semanticTechnologyReviewer;
    private final SourceCodeProjectParserUseCase previewParser;
    private final SourceCodeRelationReviewFactory relationReviewFactory;
    private final SourceCodePreviewWarningFactory warningFactory;
    private final SourceCodePreviewAnalysisPolicy previewAnalysisPolicy;

    public PreviewSourceCodeImportUseCase(SourceDirectoryScannerPort scanner) {
        this(scanner, null, null, new CompatibilityProfileNoticeFactory(), null, null);
    }

    public PreviewSourceCodeImportUseCase(
            SourceDirectoryScannerPort scanner,
            DetectSourceCompatibilityProfilesUseCase compatibilityDetector,
            LoadSourceCompatibilityCatalogUseCase catalogLoader
    ) {
        this(scanner, compatibilityDetector, catalogLoader, new CompatibilityProfileNoticeFactory(), null, null);
    }

    public PreviewSourceCodeImportUseCase(
            SourceDirectoryScannerPort scanner,
            DetectSourceCompatibilityProfilesUseCase compatibilityDetector,
            LoadSourceCompatibilityCatalogUseCase catalogLoader,
            CompatibilityProfileNoticeFactory noticeFactory
    ) {
        this(scanner, compatibilityDetector, catalogLoader, noticeFactory, null, null);
    }

    public PreviewSourceCodeImportUseCase(
            SourceDirectoryScannerPort scanner,
            DetectSourceCompatibilityProfilesUseCase compatibilityDetector,
            LoadSourceCompatibilityCatalogUseCase catalogLoader,
            CompatibilityProfileNoticeFactory noticeFactory,
            ReviewSemanticTechnologiesUseCase semanticTechnologyReviewer
    ) {
        this(scanner, compatibilityDetector, catalogLoader, noticeFactory, semanticTechnologyReviewer, null);
    }

    public PreviewSourceCodeImportUseCase(
            SourceDirectoryScannerPort scanner,
            DetectSourceCompatibilityProfilesUseCase compatibilityDetector,
            LoadSourceCompatibilityCatalogUseCase catalogLoader,
            CompatibilityProfileNoticeFactory noticeFactory,
            ReviewSemanticTechnologiesUseCase semanticTechnologyReviewer,
            SourceCodeProjectParserUseCase previewParser
    ) {
        this.scanner = Objects.requireNonNull(scanner, "scanner");
        this.compatibilityDetector = compatibilityDetector;
        this.catalogLoader = catalogLoader;
        this.noticeFactory = noticeFactory == null ? new CompatibilityProfileNoticeFactory() : noticeFactory;
        this.semanticTechnologyReviewer = semanticTechnologyReviewer;
        this.previewParser = previewParser;
        this.relationReviewFactory = new SourceCodeRelationReviewFactory();
        this.warningFactory = new SourceCodePreviewWarningFactory();
        this.previewAnalysisPolicy = new SourceCodePreviewAnalysisPolicy();
    }

    public SourceCodeImportPreview preview(SourceCodeImportRequest request) {
        SourceScanResult scan = scanner.scan(request);
        List<SourceRootImportPreview> roots = scan.sourceRoots().stream()
                .map(root -> toPreview(root, scan))
                .toList();
        List<String> suggestedViews = suggestViews(roots, scan);

        CompatibilityContext compatibility = compatibilityContext(request);
        SemanticTechnologyReviewResult semantic = semanticContext(request, scan, compatibility.reviews());
        List<CompatibilityProfileNotice> notices = noticeFactory.create(
                compatibility.reviews(),
                compatibility.catalogLoad(),
                compatibility.detection().warnings());
        SourceCodePreviewAnalysis analysis = previewAnalysis(request, scan);
        List<String> parseWarnings = analysis.warnings().stream()
                .filter(warning -> warning.category() == SourceCodePreviewWarningCategory.PARSER)
                .map(SourceCodePreviewWarning::message)
                .toList();
        List<String> warnings = mergeWarnings(
                scan.warnings(),
                compatibility.detection().warnings(),
                semantic.warnings(),
                parseWarnings);
        List<SourceCodePreviewWarning> structuredWarnings = mergeStructuredWarnings(
                warningFactory.create(
                        scan.warnings(),
                        compatibility.detection().warnings(),
                        semantic.warnings(),
                        notices,
                        semantic.reviews(),
                        null),
                analysis.warnings());

        return new SourceCodeImportPreview(
                request.projectRoot(),
                roots,
                scan.ignoredPaths().size(),
                warnings,
                suggestedViews,
                compatibility.reviews(),
                notices,
                compatibility.catalogLoad().source(),
                semantic.reviews(),
                analysis.relations(),
                structuredWarnings);
    }

    private SourceCodePreviewAnalysis previewAnalysis(SourceCodeImportRequest request, SourceScanResult scan) {
        if (previewParser == null) {
            return SourceCodePreviewAnalysis.empty();
        }
        SourceCodePreviewAnalysisPolicy.Decision decision = previewAnalysisPolicy.decide(scan);
        if (!decision.deepAnalysisAllowed()) {
            SourceCodePreviewWarning deferred = new SourceCodePreviewWarning(
                    "preview-parser-deferred",
                    SourceCodePreviewWarningSeverity.INFO,
                    SourceCodePreviewWarningCategory.PARSER,
                    decision.message(),
                    "preview-analysis-budget");
            return new SourceCodePreviewAnalysis(List.of(), List.of(deferred));
        }
        try {
            SourceCodeParseOutcome outcome = previewParser.parseDetailed(request);
            return new SourceCodePreviewAnalysis(
                    relationReviewFactory.create(outcome.project()),
                    warningFactory.create(List.of(), List.of(), List.of(), List.of(), List.of(), outcome));
        } catch (RuntimeException exception) {
            SourceCodePreviewWarning warning = new SourceCodePreviewWarning(
                    "preview-parser-failure",
                    SourceCodePreviewWarningSeverity.WARNING,
                    SourceCodePreviewWarningCategory.PARSER,
                    "No se pudo calcular la confianza y las relaciones candidatas en la vista previa: " + detail(exception),
                    "preview-parser");
            return new SourceCodePreviewAnalysis(List.of(), List.of(warning));
        }
    }

    private CompatibilityContext compatibilityContext(SourceCodeImportRequest request) {
        if (compatibilityDetector == null || catalogLoader == null) {
            return new CompatibilityContext(
                    new SourceCompatibilityDetectionResult(request.projectRoot(), List.of(), List.of()),
                    fallbackCatalog(List.of()),
                    List.of());
        }

        SourceCompatibilityDetectionResult detection;
        try {
            detection = compatibilityDetector.detect(request);
        } catch (RuntimeException exception) {
            detection = new SourceCompatibilityDetectionResult(
                    request.projectRoot(),
                    List.of(),
                    List.of("No se pudo autodetectar el perfil versionado para la vista previa: " + detail(exception)));
        }

        CompatibilityCatalogLoadResult catalogLoad;
        try {
            catalogLoad = catalogLoader.load();
        } catch (RuntimeException exception) {
            catalogLoad = fallbackCatalog(List.of(
                    "No se pudo cargar el catálogo persistido; se usó la semilla embebida. " + detail(exception)));
        }

        CompatibilityCatalog catalog = catalogLoad.catalog();
        List<SourceCompatibilityProfileReview> reviews = detection.profiles().stream()
                .map(profile -> new SourceCompatibilityProfileReview(profile, catalog.evaluate(profile)))
                .toList();
        return new CompatibilityContext(detection, catalogLoad, reviews);
    }

    private SemanticTechnologyReviewResult semanticContext(
            SourceCodeImportRequest request,
            SourceScanResult scan,
            List<SourceCompatibilityProfileReview> profiles
    ) {
        if (semanticTechnologyReviewer == null) {
            return new SemanticTechnologyReviewResult(List.of(), List.of());
        }
        try {
            return semanticTechnologyReviewer.review(request, scan, profiles);
        } catch (RuntimeException exception) {
            return new SemanticTechnologyReviewResult(
                    List.of(),
                    List.of("No se pudo preparar la revisión de tecnologías y riesgo semántico: " + detail(exception)));
        }
    }

    private CompatibilityCatalogLoadResult fallbackCatalog(List<String> warnings) {
        return new CompatibilityCatalogLoadResult(
                DefaultSourceCompatibilityCatalog.create(),
                CompatibilityCatalogLoadSource.EMBEDDED_FALLBACK,
                "",
                warnings);
    }

    private SourceRootImportPreview toPreview(SourceRoot root, SourceScanResult scan) {
        Map<SourceLanguage, Long> counts = new EnumMap<>(SourceLanguage.class);
        for (SourceFileCandidate file : scan.filesForRoot(root.id())) {
            counts.merge(file.language(), 1L, Long::sum);
        }
        return new SourceRootImportPreview(
                root.id(),
                root.displayName(),
                root.path(),
                root.kind(),
                root.languageVersions(),
                counts);
    }

    private List<String> suggestViews(List<SourceRootImportPreview> roots, SourceScanResult scan) {
        List<String> views = new ArrayList<>();
        views.add("Resumen");
        if (roots.stream().anyMatch(root -> root.kind() == SourceRootKind.BACKEND)) {
            views.add("Backend");
        }
        if (roots.stream().anyMatch(root -> root.kind() == SourceRootKind.FRONTEND)) {
            views.add("Frontend");
        }
        if (scan.hasFiles() && roots.size() > 1) {
            views.add("Integración API");
        }
        views.add("Mega vista");
        return List.copyOf(views);
    }

    @SafeVarargs
    private static List<String> mergeWarnings(List<String>... groups) {
        List<String> merged = new ArrayList<>();
        for (List<String> group : groups) {
            addUnique(merged, group);
        }
        return List.copyOf(merged);
    }

    @SafeVarargs
    private static List<SourceCodePreviewWarning> mergeStructuredWarnings(List<SourceCodePreviewWarning>... groups) {
        List<SourceCodePreviewWarning> merged = new ArrayList<>();
        for (List<SourceCodePreviewWarning> group : groups) {
            for (SourceCodePreviewWarning warning : group == null ? List.<SourceCodePreviewWarning>of() : group) {
                boolean duplicate = merged.stream().anyMatch(existing ->
                        existing.category() == warning.category()
                                && existing.message().equalsIgnoreCase(warning.message()));
                if (!duplicate) {
                    merged.add(warning);
                }
            }
        }
        return List.copyOf(merged);
    }

    private static void addUnique(List<String> target, List<String> values) {
        for (String value : values == null ? List.<String>of() : values) {
            String normalized = value == null ? "" : value.strip();
            if (!normalized.isBlank() && !target.contains(normalized)) {
                target.add(normalized);
            }
        }
    }

    private static String detail(RuntimeException exception) {
        return exception.getMessage() == null || exception.getMessage().isBlank()
                ? exception.getClass().getSimpleName()
                : exception.getMessage().strip();
    }

    private record CompatibilityContext(
            SourceCompatibilityDetectionResult detection,
            CompatibilityCatalogLoadResult catalogLoad,
            List<SourceCompatibilityProfileReview> reviews
    ) {
        private CompatibilityContext {
            reviews = List.copyOf(reviews == null ? List.of() : reviews);
        }
    }
}
