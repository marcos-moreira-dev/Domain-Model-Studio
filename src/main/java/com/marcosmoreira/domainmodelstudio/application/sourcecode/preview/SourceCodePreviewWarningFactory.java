package com.marcosmoreira.domainmodelstudio.application.sourcecode.preview;

import com.marcosmoreira.domainmodelstudio.application.sourcecode.ParsedCodeMetadataKeys;
import com.marcosmoreira.domainmodelstudio.application.sourcecode.SourceCodeParseOutcome;
import com.marcosmoreira.domainmodelstudio.application.sourcecode.compatibility.CompatibilityProfileNotice;
import com.marcosmoreira.domainmodelstudio.application.sourcecode.compatibility.CompatibilityProfileNoticeSeverity;
import com.marcosmoreira.domainmodelstudio.application.sourcecode.semantic.SemanticTechnologyReview;

import java.util.ArrayList;
import java.util.LinkedHashMap;
import java.util.List;

/** Convierte warnings dispersos del pipeline en un inventario filtrable y sin duplicados. */
public final class SourceCodePreviewWarningFactory {

    public List<SourceCodePreviewWarning> create(
            List<String> scanWarnings,
            List<String> compatibilityWarnings,
            List<String> semanticWarnings,
            List<CompatibilityProfileNotice> notices,
            List<SemanticTechnologyReview> technologyReviews,
            SourceCodeParseOutcome parseOutcome
    ) {
        LinkedHashMap<String, SourceCodePreviewWarning> out = new LinkedHashMap<>();
        addMessages(out, "scan", SourceCodePreviewWarningSeverity.WARNING,
                SourceCodePreviewWarningCategory.SCAN, scanWarnings, "scanner");
        addMessages(out, "compat", SourceCodePreviewWarningSeverity.WARNING,
                SourceCodePreviewWarningCategory.COMPATIBILITY, compatibilityWarnings, "compatibility");
        addMessages(out, "semantic", SourceCodePreviewWarningSeverity.WARNING,
                SourceCodePreviewWarningCategory.SEMANTIC_SUPPORT, semanticWarnings, "semantic-review");

        if (notices != null) {
            for (CompatibilityProfileNotice notice : notices) {
                SourceCodePreviewWarning warning = new SourceCodePreviewWarning(
                        "notice:" + notice.code() + ":" + notice.sourceRootId(),
                        severity(notice.severity()),
                        SourceCodePreviewWarningCategory.COMPATIBILITY,
                        notice.message() + " Acción: " + notice.action(),
                        notice.sourceRootId());
                out.putIfAbsent(key(warning), warning);
            }
        }
        if (technologyReviews != null) {
            for (SemanticTechnologyReview review : technologyReviews) {
                if (!review.requiresAttention()) {
                    continue;
                }
                SourceCodePreviewWarning warning = new SourceCodePreviewWarning(
                        "semantic-risk:" + review.detection().technologyId() + ":" + review.detection().sourceRootId(),
                        SourceCodePreviewWarningSeverity.ACTION_REQUIRED,
                        SourceCodePreviewWarningCategory.SEMANTIC_SUPPORT,
                        review.resolution().support().cautionMessage().isBlank()
                                ? "La tecnología detectada puede expresar estructura mediante semántica no soportada."
                                : review.resolution().support().cautionMessage(),
                        review.detection().displayName());
                out.putIfAbsent(key(warning), warning);
            }
        }
        if (parseOutcome != null) {
            addMessages(out, "parser", SourceCodePreviewWarningSeverity.WARNING,
                    SourceCodePreviewWarningCategory.PARSER,
                    parseOutcome.project().warnings(), "parser");
            parseOutcome.parserExecutions().stream()
                    .filter(trace -> trace.degraded())
                    .forEach(trace -> {
                        String finding = trace.findings().isEmpty() ? "" : " " + trace.findings().getFirst();
                        SourceCodePreviewWarning warning = new SourceCodePreviewWarning(
                                "parser-trace:" + trace.sourceRootId() + ":" + trace.language().name(),
                                SourceCodePreviewWarningSeverity.WARNING,
                                SourceCodePreviewWarningCategory.PARSER,
                                "Análisis " + trace.capabilityLevel().name().toLowerCase() + " con "
                                        + (trace.backendDisplayName().isBlank() ? "backend no disponible" : trace.backendDisplayName())
                                        + "." + finding,
                                trace.sourceRootDisplayName());
                        out.putIfAbsent(key(warning), warning);
                    });
            parseOutcome.project().relations().stream()
                    .filter(relation -> !relation.isResolved())
                    .filter(relation -> relation.metadata().containsKey(ParsedCodeMetadataKeys.TYPE_RESOLUTION_STATUS))
                    .forEach(relation -> {
                        SourceCodePreviewWarning warning = new SourceCodePreviewWarning(
                                "relation:" + relation.id(),
                                SourceCodePreviewWarningSeverity.INFO,
                                SourceCodePreviewWarningCategory.RELATION_RESOLUTION,
                                "No se resolvió de forma única el destino de la relación hacia '"
                                        + relation.targetTypeName() + "'.",
                                relation.sourceSpan().compactLabel());
                        out.putIfAbsent(key(warning), warning);
                    });
        }
        return List.copyOf(out.values());
    }

    private static void addMessages(
            LinkedHashMap<String, SourceCodePreviewWarning> out,
            String prefix,
            SourceCodePreviewWarningSeverity severity,
            SourceCodePreviewWarningCategory category,
            List<String> messages,
            String source
    ) {
        if (messages == null) {
            return;
        }
        int index = 0;
        for (String message : messages) {
            if (message == null || message.isBlank()) {
                continue;
            }
            SourceCodePreviewWarning warning = new SourceCodePreviewWarning(
                    prefix + ":" + index++, severity, category, message, source);
            out.putIfAbsent(key(warning), warning);
        }
    }

    private static SourceCodePreviewWarningSeverity severity(CompatibilityProfileNoticeSeverity severity) {
        return switch (severity) {
            case INCOMPATIBLE -> SourceCodePreviewWarningSeverity.ACTION_REQUIRED;
            case DEGRADED, AMBIGUOUS, RECOVERY -> SourceCodePreviewWarningSeverity.WARNING;
        };
    }

    private static String key(SourceCodePreviewWarning warning) {
        return warning.category().name() + "|" + warning.message().strip().toLowerCase();
    }
}
