package com.marcosmoreira.domainmodelstudio.infrastructure.sourcecode.typescript.compilerapi;

/** Nivel de confianza operativo asignado al runtime externo antes de ejecutarlo. */
public enum TypeScriptCompilerApiRuntimeTrust {
    MANAGED(true),
    USER_CONFIGURED(true),
    SYSTEM_DISCOVERED(true),
    PROJECT_APPROVED(true),
    UNTRUSTED(false);

    private final boolean executionAllowed;

    TypeScriptCompilerApiRuntimeTrust(boolean executionAllowed) {
        this.executionAllowed = executionAllowed;
    }

    public boolean executionAllowed() {
        return executionAllowed;
    }
}
