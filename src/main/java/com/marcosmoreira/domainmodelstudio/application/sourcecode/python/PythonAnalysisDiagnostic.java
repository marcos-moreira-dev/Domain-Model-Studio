package com.marcosmoreira.domainmodelstudio.application.sourcecode.python;

/** Diagnóstico estable del worker, sin stack traces internos como contrato de producto. */
public record PythonAnalysisDiagnostic(
        String code,
        PythonAnalysisDiagnosticSeverity severity,
        String message,
        String relativePath,
        int line,
        int column
) {
    public PythonAnalysisDiagnostic {
        code = code == null ? "" : code.strip();
        severity = severity == null ? PythonAnalysisDiagnosticSeverity.WARNING : severity;
        message = message == null ? "" : message.strip();
        relativePath = relativePath == null ? "" : relativePath.strip();
        if (code.isBlank() || message.isBlank()) {
            throw new IllegalArgumentException("Los diagnósticos Python requieren code y message.");
        }
        line = Math.max(0, line);
        column = Math.max(0, column);
    }
}
