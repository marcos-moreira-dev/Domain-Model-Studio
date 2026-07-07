package com.marcosmoreira.domainmodelstudio.infrastructure.sourcecode.python;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertThrows;
import static org.junit.jupiter.api.Assertions.assertTrue;

import com.marcosmoreira.domainmodelstudio.application.sourcecode.SourceLanguage;
import com.marcosmoreira.domainmodelstudio.application.sourcecode.SourceLanguageVersion;
import com.marcosmoreira.domainmodelstudio.application.sourcecode.python.PythonAnalysisFile;
import com.marcosmoreira.domainmodelstudio.application.sourcecode.python.PythonAnalysisRequest;
import com.marcosmoreira.domainmodelstudio.application.sourcecode.python.PythonAnalysisStatus;
import com.marcosmoreira.domainmodelstudio.application.sourcecode.python.PythonEngineLimits;
import java.nio.file.Path;
import java.util.List;
import org.junit.jupiter.api.Test;

class PythonEngineProtocolJsonCodecTest {
    private final PythonEngineProtocolJsonCodec codec = new PythonEngineProtocolJsonCodec();

    @Test
    void requestIsVersionedAndNormalizesRelativePaths() {
        Path root = Path.of("project").toAbsolutePath();
        var request = new PythonAnalysisRequest(
                "req-1", root,
                SourceLanguageVersion.hinted(SourceLanguage.PYTHON, "3.12"),
                List.of(new PythonAnalysisFile(root.resolve("pkg/model.py"), Path.of("pkg/model.py"), 42)),
                PythonEngineLimits.defaults());

        String json = codec.analysisRequest(request);

        assertTrue(json.contains("\"schemaVersion\":1"));
        assertTrue(json.contains("\"protocolVersion\":\"1.0\""));
        assertTrue(json.contains("\"operation\":\"analyze\""));
        assertTrue(json.contains("pkg/model.py"));
    }

    @Test
    void decodesCapabilityWithoutEquatingRuntimeToStructuralSupport() {
        String json = """
                {"schemaVersion":1,"protocolVersion":"1.0","requestId":"probe",
                 "engine":{"id":"dms-python-engine","version":"1.0","runtimeVersion":"3.12.4"},
                 "capability":{"available":true,"structuralAnalysisAvailable":false,
                 "minimumLanguageVersion":"","maximumLanguageVersion":"",
                 "features":["versioned-protocol-v1"],"projectExecutionAllowed":false,
                 "projectImportsAllowed":false,"findings":[]}}
                """;

        var capability = codec.decodeCapability(json);

        assertTrue(capability.available());
        assertTrue(capability.isolatedFromProjectExecution());
        assertEquals(false, capability.structuralAnalysisAvailable());
    }

    @Test
    void unknownSchemaIsRejected() {
        String json = """
                {"schemaVersion":99,"protocolVersion":"1.0","requestId":"probe",
                 "engine":{"id":"dms-python-engine","version":"1","runtimeVersion":"3.12"},
                 "capability":{}}
                """;

        var exception = assertThrows(PythonEngineExecutionException.class, () -> codec.decodeCapability(json));
        assertEquals(PythonEngineFailureReason.INVALID_PROTOCOL, exception.reason());
    }

    @Test
    void unsupportedAnalysisResponseRemainsStableAndTyped() {
        String json = """
                {"schemaVersion":1,"protocolVersion":"1.0","requestId":"req-7",
                 "engine":{"id":"dms-python-engine","version":"1.0","runtimeVersion":"3.12.4"},
                 "status":"UNSUPPORTED","diagnostics":[{"code":"PYTHON_STRUCTURAL_ANALYSIS_UNAVAILABLE",
                 "severity":"WARNING","message":"not enabled","relativePath":"","line":0,"column":0}],
                 "payload":{"types":[],"relations":[]}}
                """;

        var result = codec.decodeAnalysisResult(json);

        assertEquals(PythonAnalysisStatus.UNSUPPORTED, result.status());
        assertEquals("req-7", result.requestId());
        assertEquals(1, result.diagnostics().size());
    }
}
