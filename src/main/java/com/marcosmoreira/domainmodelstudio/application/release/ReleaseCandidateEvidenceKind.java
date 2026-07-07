package com.marcosmoreira.domainmodelstudio.application.release;

/** Tipo de evidencia exigida para cerrar un release candidate local. */
public enum ReleaseCandidateEvidenceKind {
    /** Script versionado que debe existir en el repositorio. */
    SCRIPT,
    /** Documento versionado que debe existir antes de ejecutar el cierre. */
    DOCUMENT,
    /** Reporte versionado que se completa manualmente durante el smoke. */
    MANUAL_REPORT,
    /** Artefacto generado durante la ejecución local del flujo. */
    GENERATED_ARTIFACT,
    /** Log generado durante pruebas, empaquetado o verificación local. */
    GENERATED_LOG
}
