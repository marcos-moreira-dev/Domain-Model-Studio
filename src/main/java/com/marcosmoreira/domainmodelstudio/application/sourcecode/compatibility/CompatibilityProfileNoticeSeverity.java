package com.marcosmoreira.domainmodelstudio.application.sourcecode.compatibility;

/** Severidad orientada a intervención; no se usa para mensajes pasivos de estado. */
public enum CompatibilityProfileNoticeSeverity {
    INCOMPATIBLE,
    DEGRADED,
    AMBIGUOUS,
    RECOVERY
}
