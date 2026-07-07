package com.marcosmoreira.domainmodelstudio.infrastructure.sourcecode.python;

import com.marcosmoreira.domainmodelstudio.application.sourcecode.python.PythonAnalysisDiagnostic;
import com.marcosmoreira.domainmodelstudio.application.sourcecode.python.PythonAnalysisDiagnosticSeverity;
import com.marcosmoreira.domainmodelstudio.application.sourcecode.python.PythonAnalysisFile;
import com.marcosmoreira.domainmodelstudio.application.sourcecode.python.PythonAnalysisRequest;
import com.marcosmoreira.domainmodelstudio.application.sourcecode.python.PythonAnalysisResult;
import com.marcosmoreira.domainmodelstudio.application.sourcecode.python.PythonAnalysisStatus;
import com.marcosmoreira.domainmodelstudio.application.sourcecode.python.PythonEngineCapability;
import com.marcosmoreira.domainmodelstudio.application.sourcecode.python.PythonEngineIdentity;
import com.marcosmoreira.domainmodelstudio.application.sourcecode.python.PythonEngineProtocol;
import com.marcosmoreira.domainmodelstudio.infrastructure.sourcecode.json.MinimalJsonParser;
import java.util.ArrayList;
import java.util.LinkedHashMap;
import java.util.LinkedHashSet;
import java.util.List;
import java.util.Map;
import java.util.Set;

/** Codec estricto del protocolo v1 del worker Python. */
public final class PythonEngineProtocolJsonCodec {

    public String capabilitiesRequest(String requestId) {
        Map<String, Object> root = baseRequest(requestId, "capabilities");
        return PythonProtocolJsonWriter.write(root);
    }

    public String analysisRequest(PythonAnalysisRequest request) {
        if (request == null) throw new IllegalArgumentException("La solicitud Python no puede ser nula.");
        Map<String, Object> root = baseRequest(request.requestId(), "analyze");
        root.put("sourceRoot", request.sourceRoot().toString());
        root.put("requestedPythonVersion", request.requestedLanguageVersion().versionHint());
        root.put("limits", Map.of(
                "maxFiles", request.limits().maxFiles(),
                "maxTotalSourceBytes", request.limits().maxTotalSourceBytes(),
                "maxResultBytes", request.limits().maxResultBytes()));
        List<Map<String, Object>> files = new ArrayList<>();
        for (PythonAnalysisFile file : request.files()) {
            Map<String, Object> encoded = new LinkedHashMap<>();
            encoded.put("absolutePath", file.absolutePath().toString());
            encoded.put("relativePath", file.relativePath().toString().replace('\\', '/'));
            encoded.put("sizeBytes", file.sizeBytes());
            files.add(encoded);
        }
        root.put("files", files);
        return PythonProtocolJsonWriter.write(root);
    }

    public PythonEngineCapability decodeCapability(String json) {
        Map<String, Object> root = protocolObject(json);
        PythonEngineIdentity identity = identity(root);
        Map<String, Object> capability = MinimalJsonParser.object(root.get("capability"));
        return new PythonEngineCapability(
                identity,
                bool(capability.get("available")),
                bool(capability.get("structuralAnalysisAvailable")),
                string(capability.get("minimumLanguageVersion")),
                string(capability.get("maximumLanguageVersion")),
                stringsSet(capability.get("features")),
                bool(capability.get("projectExecutionAllowed")),
                bool(capability.get("projectImportsAllowed")),
                strings(capability.get("findings")));
    }

    public PythonAnalysisResult decodeAnalysisResult(String json) {
        Map<String, Object> root = protocolObject(json);
        PythonEngineIdentity identity = identity(root);
        String requestId = requiredString(root.get("requestId"), "requestId");
        PythonAnalysisStatus status;
        try {
            status = PythonAnalysisStatus.valueOf(requiredString(root.get("status"), "status"));
        } catch (IllegalArgumentException exception) {
            throw invalid("status desconocido", exception);
        }
        List<PythonAnalysisDiagnostic> diagnostics = new ArrayList<>();
        for (Object item : MinimalJsonParser.array(root.get("diagnostics"))) {
            Map<String, Object> object = MinimalJsonParser.object(item);
            diagnostics.add(new PythonAnalysisDiagnostic(
                    requiredString(object.get("code"), "diagnostic.code"),
                    severity(object.get("severity")),
                    requiredString(object.get("message"), "diagnostic.message"),
                    string(object.get("relativePath")),
                    integer(object.get("line")),
                    integer(object.get("column"))));
        }
        Map<String, Object> payload = new LinkedHashMap<>(MinimalJsonParser.object(root.get("payload")));
        return new PythonAnalysisResult(requestId, identity, status, diagnostics, payload);
    }

    private static Map<String, Object> baseRequest(String requestId, String operation) {
        String normalized = requestId == null ? "" : requestId.strip();
        if (normalized.isBlank()) throw new IllegalArgumentException("requestId no puede estar vacío.");
        Map<String, Object> root = new LinkedHashMap<>();
        root.put("schemaVersion", PythonEngineProtocol.SCHEMA_VERSION);
        root.put("protocolVersion", PythonEngineProtocol.PROTOCOL_VERSION);
        root.put("operation", operation);
        root.put("requestId", normalized);
        return root;
    }

    private static Map<String, Object> protocolObject(String json) {
        Object parsed;
        try {
            parsed = MinimalJsonParser.parse(json);
        } catch (RuntimeException exception) {
            throw invalid("JSON inválido", exception);
        }
        Map<String, Object> root = MinimalJsonParser.object(parsed);
        if (root.isEmpty()) throw invalid("La raíz del protocolo debe ser un objeto JSON", null);
        int schemaVersion = integer(root.get("schemaVersion"));
        String protocolVersion = string(root.get("protocolVersion"));
        if (schemaVersion != PythonEngineProtocol.SCHEMA_VERSION) {
            throw invalid("schemaVersion incompatible: " + schemaVersion, null);
        }
        if (!PythonEngineProtocol.PROTOCOL_VERSION.equals(protocolVersion)) {
            throw invalid("protocolVersion incompatible: " + protocolVersion, null);
        }
        return root;
    }

    private static PythonEngineIdentity identity(Map<String, Object> root) {
        Map<String, Object> engine = MinimalJsonParser.object(root.get("engine"));
        return new PythonEngineIdentity(
                requiredString(engine.get("id"), "engine.id"),
                string(engine.get("version")),
                string(engine.get("runtimeVersion")),
                requiredString(root.get("protocolVersion"), "protocolVersion"),
                integer(root.get("schemaVersion")));
    }

    private static PythonAnalysisDiagnosticSeverity severity(Object value) {
        try {
            return PythonAnalysisDiagnosticSeverity.valueOf(requiredString(value, "severity"));
        } catch (IllegalArgumentException exception) {
            throw invalid("severity desconocida", exception);
        }
    }

    private static List<String> strings(Object value) {
        return MinimalJsonParser.array(value).stream()
                .map(MinimalJsonParser::string)
                .filter(text -> !text.isBlank())
                .toList();
    }

    private static Set<String> stringsSet(Object value) {
        return Set.copyOf(new LinkedHashSet<>(strings(value)));
    }

    private static boolean bool(Object value) {
        return value instanceof Boolean flag && flag;
    }

    private static int integer(Object value) {
        return value instanceof Number number ? number.intValue() : 0;
    }

    private static String string(Object value) {
        return MinimalJsonParser.string(value).strip();
    }

    private static String requiredString(Object value, String label) {
        String normalized = string(value);
        if (normalized.isBlank()) throw invalid(label + " no puede estar vacío", null);
        return normalized;
    }

    private static PythonEngineExecutionException invalid(String message, Throwable cause) {
        return cause == null
                ? new PythonEngineExecutionException(PythonEngineFailureReason.INVALID_PROTOCOL, message)
                : new PythonEngineExecutionException(PythonEngineFailureReason.INVALID_PROTOCOL, message, cause);
    }
}
