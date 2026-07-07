package com.marcosmoreira.domainmodelstudio.infrastructure.sourcecode.semantic;

import com.marcosmoreira.domainmodelstudio.application.sourcecode.ParsedCodeProject;
import com.marcosmoreira.domainmodelstudio.application.sourcecode.semantic.ExecutableSemanticPlugin;
import com.marcosmoreira.domainmodelstudio.application.sourcecode.semantic.SemanticPluginExecutionPhase;

/** Plugin semántico que transforma conservadoramente un proyecto neutral ya parseado. */
public interface ParsedCodeProjectSemanticPlugin extends ExecutableSemanticPlugin {
    @Override
    default SemanticPluginExecutionPhase phase() {
        return SemanticPluginExecutionPhase.PROJECT_POST_PROCESSING;
    }

    ParsedCodeProject enrich(ParsedCodeProject project);
}
