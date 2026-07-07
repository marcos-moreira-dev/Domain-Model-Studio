package com.marcosmoreira.domainmodelstudio.infrastructure.sourcecode.python;

import com.marcosmoreira.domainmodelstudio.application.sourcecode.ParsedCodeProject;
import com.marcosmoreira.domainmodelstudio.application.sourcecode.SourceLanguage;
import com.marcosmoreira.domainmodelstudio.application.sourcecode.semantic.SemanticPluginIds;
import com.marcosmoreira.domainmodelstudio.infrastructure.sourcecode.semantic.ParsedCodeProjectSemanticPlugin;
import java.util.List;

/** Bindings ejecutables Python incluidos en la distribución. */
public final class PythonSemanticPluginBindings {
    private PythonSemanticPluginBindings() {}

    public static List<ParsedCodeProjectSemanticPlugin> create() {
        return List.of(new DjangoOrmPlugin(), new FastApiHttpPlugin());
    }

    private static final class FastApiHttpPlugin implements ParsedCodeProjectSemanticPlugin {
        private final PythonFastApiHttpSemanticEnricher delegate = new PythonFastApiHttpSemanticEnricher();
        @Override public String pluginId() { return SemanticPluginIds.FASTAPI_HTTP; }
        @Override public SourceLanguage language() { return SourceLanguage.PYTHON; }
        @Override public int order() { return 120; }
        @Override public ParsedCodeProject enrich(ParsedCodeProject project) { return delegate.enrich(project); }
    }

    private static final class DjangoOrmPlugin implements ParsedCodeProjectSemanticPlugin {
        private final PythonDjangoOrmSemanticEnricher delegate = new PythonDjangoOrmSemanticEnricher();
        @Override public String pluginId() { return SemanticPluginIds.DJANGO_ORM; }
        @Override public SourceLanguage language() { return SourceLanguage.PYTHON; }
        @Override public int order() { return 100; }
        @Override public ParsedCodeProject enrich(ParsedCodeProject project) { return delegate.enrich(project); }
    }
}
