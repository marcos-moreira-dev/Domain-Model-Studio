package com.marcosmoreira.domainmodelstudio.infrastructure.sourcecode.python;

public final class PythonEngineExecutionException extends RuntimeException {
    private final PythonEngineFailureReason reason;

    public PythonEngineExecutionException(PythonEngineFailureReason reason, String message) {
        super(message);
        this.reason = reason == null ? PythonEngineFailureReason.INVALID_PROTOCOL : reason;
    }

    public PythonEngineExecutionException(PythonEngineFailureReason reason, String message, Throwable cause) {
        super(message, cause);
        this.reason = reason == null ? PythonEngineFailureReason.INVALID_PROTOCOL : reason;
    }

    public PythonEngineFailureReason reason() {
        return reason;
    }
}
