package com.marcosmoreira.domainmodelstudio.infrastructure.sourcecode.typescript;

import com.marcosmoreira.domainmodelstudio.application.sourcecode.ParsedCodeAnnotation;
import com.marcosmoreira.domainmodelstudio.application.sourcecode.ParsedCodeConfidence;
import com.marcosmoreira.domainmodelstudio.application.sourcecode.ParsedCodeFrameworkFacet;
import com.marcosmoreira.domainmodelstudio.application.sourcecode.ParsedCodeImport;
import com.marcosmoreira.domainmodelstudio.application.sourcecode.SourceLanguage;
import com.marcosmoreira.domainmodelstudio.application.sourcecode.semantic.ExecutableSemanticPlugin;
import com.marcosmoreira.domainmodelstudio.application.sourcecode.semantic.SemanticPluginExecutionPhase;
import java.util.List;
import java.util.Map;

/** Plugin ejecutable de enriquecimiento semántico por tipo TypeScript. */
public interface TypeScriptTypeSemanticPlugin extends ExecutableSemanticPlugin {
    @Override
    default SourceLanguage language() { return SourceLanguage.TYPESCRIPT; }

    @Override
    default SemanticPluginExecutionPhase phase() { return SemanticPluginExecutionPhase.TYPESCRIPT_TYPE_ENRICHMENT; }

    Contribution enrich(List<ParsedCodeAnnotation> annotations,
                        List<ParsedCodeImport> imports,
                        ParsedCodeConfidence confidence);

    record Contribution(List<ParsedCodeFrameworkFacet> facets,
                        List<String> stereotypes,
                        Map<String, String> metadata) {
        public Contribution {
            facets = List.copyOf(facets == null ? List.of() : facets);
            stereotypes = List.copyOf(stereotypes == null ? List.of() : stereotypes);
            metadata = Map.copyOf(metadata == null ? Map.of() : metadata);
        }

        public static Contribution empty() { return new Contribution(List.of(), List.of(), Map.of()); }
    }
}
