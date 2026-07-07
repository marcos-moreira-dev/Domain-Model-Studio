package com.marcosmoreira.domainmodelstudio.infrastructure.sourcecode.python;

public enum PythonEngineFailureReason {
    RUNTIME_UNAVAILABLE,
    START_FAILURE,
    TIMEOUT,
    REQUEST_LIMIT,
    STDOUT_LIMIT,
    STDERR_LIMIT,
    EMPTY_OUTPUT,
    INVALID_PROTOCOL,
    PROCESS_EXIT,
    OUTPUT_READ_FAILURE,
    CANCELLED
}
