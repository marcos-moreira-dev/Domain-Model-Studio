package com.marcosmoreira.domainmodelstudio.infrastructure.sourcecode.typescript.compilerapi;

/** Error tipado del proceso externo; permite fallback y avisos sin depender del texto libre. */
public final class TypeScriptCompilerApiExecutionException extends IllegalStateException {
    private final TypeScriptCompilerApiFailureReason reason;

    public TypeScriptCompilerApiExecutionException(TypeScriptCompilerApiFailureReason reason, String message) {
        super(message);
        this.reason = reason == null ? TypeScriptCompilerApiFailureReason.INVALID_PROTOCOL : reason;
    }

    public TypeScriptCompilerApiExecutionException(
            TypeScriptCompilerApiFailureReason reason,
            String message,
            Throwable cause
    ) {
        super(message, cause);
        this.reason = reason == null ? TypeScriptCompilerApiFailureReason.INVALID_PROTOCOL : reason;
    }

    public TypeScriptCompilerApiFailureReason reason() {
        return reason;
    }
}
