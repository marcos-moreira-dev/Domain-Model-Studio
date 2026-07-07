package com.marcosmoreira.domainmodelstudio.presentation.shell;

/** Decisión explícita al cerrar en bloque pestañas con cambios pendientes. */
enum BulkCloseDecision {
    SAVE_ALL_AND_CLOSE,
    DISCARD_AND_CLOSE,
    CANCEL
}
