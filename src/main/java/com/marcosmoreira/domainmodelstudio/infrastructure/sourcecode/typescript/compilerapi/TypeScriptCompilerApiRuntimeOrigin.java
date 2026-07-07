package com.marcosmoreira.domainmodelstudio.infrastructure.sourcecode.typescript.compilerapi;

/** Procedencia auditable del runtime TypeScript que DMS pretende ejecutar. */
public enum TypeScriptCompilerApiRuntimeOrigin {
    /** Runtime fijado por una configuración administrada de DMS. */
    MANAGED_CONFIGURATION,
    /** Ruta explícita proporcionada conscientemente por el usuario/entorno. */
    EXPLICIT_OVERRIDE,
    /** Instalación global descubierta mediante herramientas del sistema. */
    GLOBAL_INSTALLATION,
    /** Dependencia del proyecto abierto, habilitada solo mediante opt-in. */
    PROJECT_LOCAL,
    /** Procedencia no determinada; no debería ejecutarse sin una política explícita. */
    UNKNOWN
}
