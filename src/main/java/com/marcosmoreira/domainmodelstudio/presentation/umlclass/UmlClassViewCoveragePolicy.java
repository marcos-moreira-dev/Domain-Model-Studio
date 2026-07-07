package com.marcosmoreira.domainmodelstudio.presentation.umlclass;

import com.marcosmoreira.domainmodelstudio.application.visual.UmlClassModuleTopologyPolicy;
import com.marcosmoreira.domainmodelstudio.application.visual.UmlClassMultiLevelProjection;
import com.marcosmoreira.domainmodelstudio.domain.umlclass.UmlClassDiagramDocument;
import com.marcosmoreira.domainmodelstudio.domain.umlclass.UmlClassDiagramView;

/** Calcula cobertura visual sin confundir filtros, vista interna y semantic zoom. */
final class UmlClassViewCoveragePolicy {
    private final UmlClassModuleTopologyPolicy moduleTopology = new UmlClassModuleTopologyPolicy();

    UmlClassViewCoverageSnapshot measure(
            UmlClassDiagramDocument document,
            UmlClassDiagramView selectedView,
            UmlClassDiagramFilterResult viewScoped,
            UmlClassDiagramFilterResult filtered,
            UmlClassMultiLevelProjection projection
    ) {
        if (document == null) return UmlClassViewCoverageSnapshot.empty();
        UmlClassDiagramFilterResult safeView = viewScoped == null
                ? UmlClassDiagramFilterResult.empty() : viewScoped;
        UmlClassDiagramFilterResult safeFiltered = filtered == null
                ? UmlClassDiagramFilterResult.empty() : filtered;
        UmlClassMultiLevelProjection safeProjection = projection == null
                ? UmlClassMultiLevelProjection.empty(null) : projection;

        int total = document.classes().size();
        int inView = safeView.classes().size();
        int afterFilters = safeFiltered.classes().size();
        int rendered = safeProjection.classes().size();
        int aggregated = Math.max(0, afterFilters - rendered);
        int summarizedModules = moduleTopology.summarizedModuleCount(
                safeProjection.effectiveCollapsedModuleIds(), safeProjection.modules(), safeFiltered.classes());
        int hiddenByView = Math.max(0, total - inView);
        int hiddenByFilters = Math.max(0, inView - afterFilters);
        String viewLabel = selectedView == null ? "Todas" : selectedView.displayName();

        return new UmlClassViewCoverageSnapshot(
                viewLabel,
                total,
                inView,
                afterFilters,
                rendered,
                aggregated,
                summarizedModules,
                safeProjection.relations().size(),
                safeProjection.summarizedRelationCount(),
                hiddenByView,
                hiddenByFilters,
                safeProjection.level());
    }
}
