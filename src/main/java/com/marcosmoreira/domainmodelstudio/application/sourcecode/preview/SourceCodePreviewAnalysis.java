package com.marcosmoreira.domainmodelstudio.application.sourcecode.preview;

import java.util.List;

/** Resultado neutral de la fase de análisis enriquecido de preview. */
public record SourceCodePreviewAnalysis(
        List<SourceCodeRelationReview> relations,
        List<SourceCodePreviewWarning> warnings
) {
    public SourceCodePreviewAnalysis {
        relations = List.copyOf(relations == null ? List.of() : relations);
        warnings = List.copyOf(warnings == null ? List.of() : warnings);
    }

    public static SourceCodePreviewAnalysis empty() {
        return new SourceCodePreviewAnalysis(List.of(), List.of());
    }
}
