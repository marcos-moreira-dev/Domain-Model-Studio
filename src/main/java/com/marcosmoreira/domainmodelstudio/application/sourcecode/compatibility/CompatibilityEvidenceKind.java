package com.marcosmoreira.domainmodelstudio.application.sourcecode.compatibility;

/** Origen auditable de una versión detectada o de un override. */
public enum CompatibilityEvidenceKind {
    BUILD_DESCRIPTOR,
    BUILD_CATALOG,
    INHERITED_DESCRIPTOR,
    WORKSPACE_DESCRIPTOR,
    LOCK_FILE,
    CONFIG_FILE,
    RUNTIME_FILE,
    SOURCE_PATTERN,
    USER_OVERRIDE,
    CATALOG_DEFAULT,
    OTHER
}
