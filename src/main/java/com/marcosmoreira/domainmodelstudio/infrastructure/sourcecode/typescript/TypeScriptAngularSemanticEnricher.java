package com.marcosmoreira.domainmodelstudio.infrastructure.sourcecode.typescript;

import com.marcosmoreira.domainmodelstudio.application.sourcecode.ParsedCodeAnnotation;
import com.marcosmoreira.domainmodelstudio.application.sourcecode.ParsedCodeConfidence;
import com.marcosmoreira.domainmodelstudio.application.sourcecode.ParsedCodeFrameworkFacet;
import com.marcosmoreira.domainmodelstudio.application.sourcecode.ParsedCodeImport;
import com.marcosmoreira.domainmodelstudio.application.sourcecode.ParsedCodeMetadataKeys;
import com.marcosmoreira.domainmodelstudio.application.sourcecode.ParsedCodeSourceSpan;
import com.marcosmoreira.domainmodelstudio.application.sourcecode.semantic.SemanticPluginIds;
import com.marcosmoreira.domainmodelstudio.application.sourcecode.semantic.SourceCodeSemanticEvidenceKind;
import com.marcosmoreira.domainmodelstudio.application.sourcecode.semantic.SourceCodeSemanticSupportLevel;
import java.util.ArrayList;
import java.util.LinkedHashMap;
import java.util.LinkedHashSet;
import java.util.List;
import java.util.Locale;
import java.util.Map;
import java.util.Set;

/** Enriquecimiento Angular conservador: exige procedencia demostrable desde {@code @angular/core}. */
public final class TypeScriptAngularSemanticEnricher {
    public static final String ANGULAR_CORE = "@angular/core";
    private static final Set<String> STRUCTURAL_DECORATORS = Set.of(
            "Component", "Injectable", "Directive", "Pipe", "NgModule"
    );

    private TypeScriptAngularSemanticEnricher() {
    }

    public static Result enrich(
            List<ParsedCodeAnnotation> annotations,
            List<ParsedCodeImport> imports,
            ParsedCodeConfidence confidence
    ) {
        TypeScriptImportProvenanceIndex provenance = TypeScriptImportProvenanceIndex.from(imports);
        List<ParsedCodeFrameworkFacet> facets = new ArrayList<>();
        LinkedHashSet<String> stereotypes = new LinkedHashSet<>();
        Map<String, String> metadata = new LinkedHashMap<>();
        ParsedCodeConfidence effectiveConfidence = confidence == null ? ParsedCodeConfidence.MEDIUM : confidence;

        for (ParsedCodeAnnotation annotation : annotations == null ? List.<ParsedCodeAnnotation>of() : annotations) {
            TypeScriptImportProvenanceIndex.DecoratorOrigin origin = provenance.resolveDecorator(annotation.name())
                    .orElse(null);
            if (origin == null || !ANGULAR_CORE.equals(origin.module())) {
                continue;
            }
            String kind = origin.importedName();
            if (!STRUCTURAL_DECORATORS.contains(kind)) {
                continue;
            }
            Map<String, String> facetAttributes = new LinkedHashMap<>(annotation.arguments());
            facetAttributes.put("decoratorImportSource", ANGULAR_CORE);
            facetAttributes.put(ParsedCodeMetadataKeys.SEMANTIC_EVIDENCE_KIND,
                    SourceCodeSemanticEvidenceKind.DECORATOR.name());
            facetAttributes.put(ParsedCodeMetadataKeys.SEMANTIC_SUPPORT_LEVEL,
                    SourceCodeSemanticSupportLevel.STRUCTURAL_SEMANTICS_SUPPORTED.name());
            facetAttributes.put(ParsedCodeMetadataKeys.SEMANTIC_SUPPORT_SCOPE, "angular-core-decorators");
            facetAttributes.put(ParsedCodeMetadataKeys.SEMANTIC_PLUGIN_ID, SemanticPluginIds.ANGULAR_CORE);
            facetAttributes.put(ParsedCodeMetadataKeys.SEMANTIC_PLUGIN_VERSION, SemanticPluginIds.VERSION_1);
            facets.add(new ParsedCodeFrameworkFacet(
                    "angular",
                    kind,
                    Map.copyOf(facetAttributes),
                    annotation.sourceSpan().isKnown() ? annotation.sourceSpan() : ParsedCodeSourceSpan.none(),
                    effectiveConfidence
            ));

            String stereotype = stereotype(kind);
            if (!stereotype.isBlank()) {
                stereotypes.add(stereotype);
            }
            metadata.putIfAbsent(ParsedCodeMetadataKeys.FRAMEWORK_HINT, "angular:" + kind);
            metadata.putIfAbsent(ParsedCodeMetadataKeys.SEMANTIC_EVIDENCE_KIND,
                    SourceCodeSemanticEvidenceKind.DECORATOR.name());
            metadata.putIfAbsent(ParsedCodeMetadataKeys.SEMANTIC_SUPPORT_LEVEL,
                    SourceCodeSemanticSupportLevel.STRUCTURAL_SEMANTICS_SUPPORTED.name());
            metadata.putIfAbsent(ParsedCodeMetadataKeys.SEMANTIC_SUPPORT_SCOPE, "angular-core-decorators");
            metadata.putIfAbsent(ParsedCodeMetadataKeys.SEMANTIC_PLUGIN_ID, SemanticPluginIds.ANGULAR_CORE);
            metadata.putIfAbsent(ParsedCodeMetadataKeys.SEMANTIC_PLUGIN_VERSION, SemanticPluginIds.VERSION_1);
            metadata.putIfAbsent("angular.decoratorImportSource", ANGULAR_CORE);
            for (Map.Entry<String, String> argument : annotation.arguments().entrySet()) {
                if (isUsefulScalar(argument.getKey(), argument.getValue())) {
                    metadata.put("angular." + kind.toLowerCase(Locale.ROOT) + "." + argument.getKey(), argument.getValue());
                }
            }
        }
        return new Result(List.copyOf(facets), List.copyOf(stereotypes), Map.copyOf(metadata));
    }

    private static String stereotype(String kind) {
        return switch (kind) {
            case "Component" -> "component";
            case "Injectable" -> "injectable";
            case "Directive" -> "directive";
            case "Pipe" -> "pipe";
            case "NgModule" -> "module";
            default -> "";
        };
    }

    private static boolean isUsefulScalar(String key, String value) {
        if (key == null || key.isBlank() || value == null || value.isBlank()) {
            return false;
        }
        String normalized = value.strip();
        return normalized.length() <= 240 && !normalized.contains("=>");
    }

    public record Result(
            List<ParsedCodeFrameworkFacet> facets,
            List<String> stereotypes,
            Map<String, String> metadata
    ) {
        public Result {
            facets = List.copyOf(facets == null ? List.of() : facets);
            stereotypes = List.copyOf(stereotypes == null ? List.of() : stereotypes);
            metadata = Map.copyOf(metadata == null ? Map.of() : metadata);
        }
    }
}
