package com.marcosmoreira.domainmodelstudio.infrastructure.sourcecode.typescript;

import com.marcosmoreira.domainmodelstudio.application.sourcecode.ParsedCodeAnnotation;
import com.marcosmoreira.domainmodelstudio.application.sourcecode.ParsedCodeConfidence;
import com.marcosmoreira.domainmodelstudio.application.sourcecode.ParsedCodeImport;
import com.marcosmoreira.domainmodelstudio.application.sourcecode.semantic.SemanticPluginIds;
import java.util.List;

/** Bindings ejecutables TypeScript incluidos en la distribución. */
public final class TypeScriptSemanticPluginBindings {
    private TypeScriptSemanticPluginBindings() {}

    public static List<TypeScriptTypeSemanticPlugin> create() {
        return List.of(new AngularPlugin());
    }

    private static final class AngularPlugin implements TypeScriptTypeSemanticPlugin {
        @Override public String pluginId() { return SemanticPluginIds.ANGULAR_CORE; }
        @Override public int order() { return 100; }

        @Override
        public Contribution enrich(List<ParsedCodeAnnotation> annotations,
                                   List<ParsedCodeImport> imports,
                                   ParsedCodeConfidence confidence) {
            TypeScriptAngularSemanticEnricher.Result result = TypeScriptAngularSemanticEnricher.enrich(
                    annotations, imports, confidence);
            return new Contribution(result.facets(), result.stereotypes(), result.metadata());
        }
    }
}
