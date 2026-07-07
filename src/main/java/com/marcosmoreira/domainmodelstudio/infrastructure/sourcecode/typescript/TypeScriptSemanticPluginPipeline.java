package com.marcosmoreira.domainmodelstudio.infrastructure.sourcecode.typescript;

import com.marcosmoreira.domainmodelstudio.application.sourcecode.ParsedCodeAnnotation;
import com.marcosmoreira.domainmodelstudio.application.sourcecode.ParsedCodeConfidence;
import com.marcosmoreira.domainmodelstudio.application.sourcecode.ParsedCodeFrameworkFacet;
import com.marcosmoreira.domainmodelstudio.application.sourcecode.ParsedCodeImport;
import java.util.ArrayList;
import java.util.LinkedHashMap;
import java.util.LinkedHashSet;
import java.util.List;
import java.util.Map;

/** Ejecuta y combina plugins TypeScript en orden estable. */
public final class TypeScriptSemanticPluginPipeline {
    private final List<TypeScriptTypeSemanticPlugin> plugins;

    public TypeScriptSemanticPluginPipeline(List<TypeScriptTypeSemanticPlugin> plugins) {
        this.plugins = List.copyOf(plugins == null ? List.of() : plugins);
    }

    public TypeScriptTypeSemanticPlugin.Contribution enrich(List<ParsedCodeAnnotation> annotations,
                                                            List<ParsedCodeImport> imports,
                                                            ParsedCodeConfidence confidence) {
        List<ParsedCodeFrameworkFacet> facets = new ArrayList<>();
        LinkedHashSet<String> stereotypes = new LinkedHashSet<>();
        Map<String, String> metadata = new LinkedHashMap<>();
        for (TypeScriptTypeSemanticPlugin plugin : plugins) {
            TypeScriptTypeSemanticPlugin.Contribution contribution = plugin.enrich(annotations, imports, confidence);
            facets.addAll(contribution.facets());
            stereotypes.addAll(contribution.stereotypes());
            contribution.metadata().forEach(metadata::putIfAbsent);
        }
        return new TypeScriptTypeSemanticPlugin.Contribution(facets, List.copyOf(stereotypes), metadata);
    }
}
