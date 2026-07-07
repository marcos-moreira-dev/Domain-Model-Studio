package com.marcosmoreira.domainmodelstudio.application.sourcecode.semantic;

/** Tipo de evidencia usado por el contrato transversal del motor código a UML. */
public enum SourceCodeSemanticEvidenceKind {
    LANGUAGE_AST,
    TYPE_DECLARATION,
    FIELD_TYPE,
    CONSTRUCTOR_PARAMETER,
    METHOD_SIGNATURE,
    ANNOTATION,
    DECORATOR,
    FRAMEWORK_API,
    IMPORT_OR_DEPENDENCY,
    NAMING_CONVENTION,
    FOLDER_CONVENTION,
    USER_OVERRIDE,
    COMPATIBILITY_CATALOG,
    UNKNOWN
}
