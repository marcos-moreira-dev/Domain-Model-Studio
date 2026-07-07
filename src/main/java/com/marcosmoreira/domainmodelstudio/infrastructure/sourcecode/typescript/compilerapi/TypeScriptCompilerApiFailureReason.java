package com.marcosmoreira.domainmodelstudio.infrastructure.sourcecode.typescript.compilerapi;

/** Causa estable y auditable de fallo del proceso Compiler API. */
public enum TypeScriptCompilerApiFailureReason {
    START_FAILURE,
    REQUEST_LIMIT,
    FILE_LIMIT,
    TIMEOUT,
    CANCELLED,
    STDOUT_LIMIT,
    STDERR_LIMIT,
    OUTPUT_READ_FAILURE,
    EMPTY_OUTPUT,
    INVALID_PROTOCOL,
    PROCESS_EXIT
}
