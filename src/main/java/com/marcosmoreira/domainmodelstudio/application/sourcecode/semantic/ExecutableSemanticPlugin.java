package com.marcosmoreira.domainmodelstudio.application.sourcecode.semantic;

import com.marcosmoreira.domainmodelstudio.application.sourcecode.SourceLanguage;

/** Contrato mínimo de un plugin semántico realmente ejecutable. */
public interface ExecutableSemanticPlugin {
    String pluginId();
    SourceLanguage language();
    SemanticPluginExecutionPhase phase();

    default int order() {
        return 100;
    }
}
