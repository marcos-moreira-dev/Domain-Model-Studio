package com.marcosmoreira.domainmodelstudio.application.sourcecode.python;

import java.util.LinkedHashMap;
import java.util.List;
import java.util.Map;

/** Respuesta neutral del protocolo; el mapeo a ParsedCodeProject pertenece al adaptador de lenguaje. */
public record PythonAnalysisResult(
        String requestId,
        PythonEngineIdentity identity,
        PythonAnalysisStatus status,
        List<PythonAnalysisDiagnostic> diagnostics,
        Map<String, Object> payload
) {
    public PythonAnalysisResult {
        requestId = requestId == null ? "" : requestId.strip();
        if (requestId.isBlank() || identity == null) {
            throw new IllegalArgumentException("La respuesta Python requiere requestId e identity.");
        }
        status = status == null ? PythonAnalysisStatus.FAILED : status;
        diagnostics = List.copyOf(diagnostics == null ? List.of() : diagnostics);
        payload = Map.copyOf(new LinkedHashMap<>(payload == null ? Map.of() : payload));
    }
}
