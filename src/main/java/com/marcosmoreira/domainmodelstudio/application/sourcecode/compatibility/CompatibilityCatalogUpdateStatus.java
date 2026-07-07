package com.marcosmoreira.domainmodelstudio.application.sourcecode.compatibility;

/** Estado final de una actualización; REJECTED nunca modifica el catálogo activo. */
public enum CompatibilityCatalogUpdateStatus {
    UPDATED,
    UNCHANGED,
    REJECTED
}
