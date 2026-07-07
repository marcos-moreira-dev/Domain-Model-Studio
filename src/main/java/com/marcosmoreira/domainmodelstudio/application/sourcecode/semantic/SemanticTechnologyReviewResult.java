package com.marcosmoreira.domainmodelstudio.application.sourcecode.semantic;

import java.util.List;

/** Resultado de preparar la revisión de tecnologías para la vista previa de importación. */
public record SemanticTechnologyReviewResult(
        List<SemanticTechnologyReview> reviews,
        List<String> warnings
) {
    public SemanticTechnologyReviewResult {
        reviews = List.copyOf(reviews == null ? List.of() : reviews);
        warnings = List.copyOf(warnings == null ? List.of() : warnings);
    }

    public long attentionCount() {
        return reviews.stream().filter(SemanticTechnologyReview::requiresAttention).count();
    }
}
