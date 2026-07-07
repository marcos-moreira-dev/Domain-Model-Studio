package com.marcosmoreira.domainmodelstudio.application.sourcecode;

import com.marcosmoreira.domainmodelstudio.application.sourcecode.compatibility.CompatibilityCatalogLoadSource;
import com.marcosmoreira.domainmodelstudio.application.sourcecode.compatibility.CompatibilityProfileNotice;
import com.marcosmoreira.domainmodelstudio.application.sourcecode.compatibility.CompatibilityProfileNoticeSeverity;
import com.marcosmoreira.domainmodelstudio.application.sourcecode.compatibility.SourceCompatibilityProfileReview;
import com.marcosmoreira.domainmodelstudio.application.sourcecode.preview.SourceCodePreviewWarning;
import com.marcosmoreira.domainmodelstudio.application.sourcecode.preview.SourceCodeRelationReview;
import com.marcosmoreira.domainmodelstudio.application.sourcecode.semantic.SemanticTechnologyReview;

import java.nio.file.Path;
import java.util.EnumMap;
import java.util.List;
import java.util.Map;
import java.util.Set;
import java.util.stream.Collectors;

/** Vista previa de una importación de código fuente antes de generar el diagrama UML. */
public record SourceCodeImportPreview(
        Path projectRoot,
        List<SourceRootImportPreview> roots,
        long ignoredPathCount,
        List<String> warnings,
        List<String> suggestedViews,
        List<SourceCompatibilityProfileReview> compatibilityProfiles,
        List<CompatibilityProfileNotice> actionableNotices,
        CompatibilityCatalogLoadSource compatibilityCatalogSource,
        List<SemanticTechnologyReview> semanticTechnologyReviews,
        List<SourceCodeRelationReview> relationReviews,
        List<SourceCodePreviewWarning> structuredWarnings
) {
    public SourceCodeImportPreview {
        if (projectRoot == null) {
            throw new IllegalArgumentException("La raíz del proyecto de vista previa no puede ser nula.");
        }
        roots = List.copyOf(roots == null ? List.of() : roots);
        warnings = List.copyOf(warnings == null ? List.of() : warnings);
        suggestedViews = List.copyOf(suggestedViews == null ? List.of() : suggestedViews);
        compatibilityProfiles = List.copyOf(compatibilityProfiles == null ? List.of() : compatibilityProfiles);
        actionableNotices = List.copyOf(actionableNotices == null ? List.of() : actionableNotices);
        compatibilityCatalogSource = compatibilityCatalogSource == null
                ? CompatibilityCatalogLoadSource.EMBEDDED_FALLBACK
                : compatibilityCatalogSource;
        semanticTechnologyReviews = List.copyOf(semanticTechnologyReviews == null ? List.of() : semanticTechnologyReviews);
        relationReviews = List.copyOf(relationReviews == null ? List.of() : relationReviews);
        structuredWarnings = List.copyOf(structuredWarnings == null ? List.of() : structuredWarnings);
    }

    /** Compatibilidad con previews de la Tanda 030–036 sin revisión de relaciones. */
    public SourceCodeImportPreview(
            Path projectRoot,
            List<SourceRootImportPreview> roots,
            long ignoredPathCount,
            List<String> warnings,
            List<String> suggestedViews,
            List<SourceCompatibilityProfileReview> compatibilityProfiles,
            List<CompatibilityProfileNotice> actionableNotices,
            CompatibilityCatalogLoadSource compatibilityCatalogSource,
            List<SemanticTechnologyReview> semanticTechnologyReviews
    ) {
        this(projectRoot, roots, ignoredPathCount, warnings, suggestedViews,
                compatibilityProfiles, actionableNotices, compatibilityCatalogSource,
                semanticTechnologyReviews, List.of(), List.of());
    }

    /** Compatibilidad con previews de la Tanda 024–029 sin revisión semántica conectada. */
    public SourceCodeImportPreview(
            Path projectRoot,
            List<SourceRootImportPreview> roots,
            long ignoredPathCount,
            List<String> warnings,
            List<String> suggestedViews,
            List<SourceCompatibilityProfileReview> compatibilityProfiles,
            List<CompatibilityProfileNotice> actionableNotices,
            CompatibilityCatalogLoadSource compatibilityCatalogSource
    ) {
        this(projectRoot, roots, ignoredPathCount, warnings, suggestedViews,
                compatibilityProfiles, actionableNotices, compatibilityCatalogSource,
                List.of(), List.of(), List.of());
    }

    /** Compatibilidad con previews sin subsistema de perfiles conectado. */
    public SourceCodeImportPreview(
            Path projectRoot,
            List<SourceRootImportPreview> roots,
            long ignoredPathCount,
            List<String> warnings,
            List<String> suggestedViews
    ) {
        this(projectRoot, roots, ignoredPathCount, warnings, suggestedViews,
                List.of(), List.of(), CompatibilityCatalogLoadSource.EMBEDDED_FALLBACK,
                List.of(), List.of(), List.of());
    }

    public long totalFiles() {
        return roots.stream().mapToLong(SourceRootImportPreview::totalFiles).sum();
    }

    public boolean importable() {
        return totalFiles() > 0;
    }

    public boolean hasActionableNotices() {
        return !actionableNotices.isEmpty();
    }

    public boolean hasIncompatibilities() {
        return actionableNotices.stream()
                .anyMatch(notice -> notice.severity() == CompatibilityProfileNoticeSeverity.INCOMPATIBLE);
    }

    public long semanticAttentionCount() {
        return semanticTechnologyReviews.stream().filter(SemanticTechnologyReview::requiresAttention).count();
    }

    public boolean hasSemanticRisks() {
        return semanticAttentionCount() > 0;
    }

    public long relationReviewCount() {
        return relationReviews.stream().filter(SourceCodeRelationReview::requiresReview).count();
    }

    public boolean hasRelationCandidates() {
        return relationReviewCount() > 0;
    }

    public long structuredWarningAttentionCount() {
        return structuredWarnings.stream().filter(SourceCodePreviewWarning::requiresAttention).count();
    }

    public Map<SourceLanguage, Long> fileCountByLanguage() {
        Map<SourceLanguage, Long> counts = new EnumMap<>(SourceLanguage.class);
        for (SourceRootImportPreview root : roots) {
            root.fileCountByLanguage().forEach((language, count) -> counts.merge(language, count, Long::sum));
        }
        return Map.copyOf(counts);
    }

    public Set<SourceRootKind> detectedKinds() {
        return roots.stream().map(SourceRootImportPreview::kind).collect(Collectors.toSet());
    }
}
