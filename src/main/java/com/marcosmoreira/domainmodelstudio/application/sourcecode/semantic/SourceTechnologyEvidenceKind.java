package com.marcosmoreira.domainmodelstudio.application.sourcecode.semantic;

/** Procedencia auditable de una tecnología detectada antes de generar UML. */
public enum SourceTechnologyEvidenceKind {
    COMPATIBILITY_PROFILE,
    BUILD_DESCRIPTOR,
    LOCK_FILE,
    IMPORT,
    STRUCTURAL_SIGNAL
}
