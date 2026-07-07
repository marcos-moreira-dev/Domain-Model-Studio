package com.marcosmoreira.domainmodelstudio.application.sourcecode.semantic;

/** Forma concreta en que un plugin reconoce señales de una tecnología. */
public enum SemanticPluginSignalKind {
    ANNOTATION,
    DECORATOR,
    FRAMEWORK_API,
    IMPORT_PROVENANCE,
    TYPE_HIERARCHY,
    GENERATED_MEMBER
}
