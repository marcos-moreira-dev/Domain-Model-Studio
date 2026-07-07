package com.marcosmoreira.domainmodelstudio.application.sourcecode.semantic;

/** Fases explícitas en las que un plugin semántico puede intervenir. */
public enum SemanticPluginExecutionPhase {
    JAVA_AST_EXTRACTION,
    TYPESCRIPT_TYPE_ENRICHMENT,
    PROJECT_POST_PROCESSING
}
