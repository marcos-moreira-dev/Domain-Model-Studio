package com.marcosmoreira.domainmodelstudio.application.sourcecode.compatibility;

/** Origen efectivo del catálogo cargado; permite auditar recuperaciones sin contaminar la UI. */
public enum CompatibilityCatalogLoadSource {
    ACTIVE_PERSISTED,
    BACKUP_RECOVERY,
    EMBEDDED_FALLBACK
}
