package com.marcosmoreira.domainmodelstudio.infrastructure.sourcecode.semantic;

import com.marcosmoreira.domainmodelstudio.application.sourcecode.ParsedCodeProject;
import java.util.List;

/** Ejecuta enriquecedores post-proyecto en orden determinista. */
public final class ParsedCodeProjectSemanticPluginPipeline {
    private final List<ParsedCodeProjectSemanticPlugin> plugins;

    public ParsedCodeProjectSemanticPluginPipeline(List<ParsedCodeProjectSemanticPlugin> plugins) {
        this.plugins = List.copyOf(plugins == null ? List.of() : plugins);
    }

    public ParsedCodeProject enrich(ParsedCodeProject project) {
        ParsedCodeProject current = project;
        for (ParsedCodeProjectSemanticPlugin plugin : plugins) {
            current = plugin.enrich(current);
        }
        return current;
    }
}
