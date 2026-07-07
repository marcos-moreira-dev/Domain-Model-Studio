package com.marcosmoreira.domainmodelstudio.infrastructure.sourcecode.python;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertFalse;
import static org.junit.jupiter.api.Assertions.assertThrows;
import static org.junit.jupiter.api.Assertions.assertTrue;

import com.marcosmoreira.domainmodelstudio.application.sourcecode.SourceLanguage;
import com.marcosmoreira.domainmodelstudio.application.sourcecode.SourceLanguageVersion;
import com.marcosmoreira.domainmodelstudio.application.sourcecode.python.PythonAnalysisRequest;
import com.marcosmoreira.domainmodelstudio.application.sourcecode.python.PythonAnalysisStatus;
import com.marcosmoreira.domainmodelstudio.application.sourcecode.python.PythonEngineLimits;
import java.nio.file.Path;
import java.time.Duration;
import java.util.List;
import java.util.Optional;
import org.junit.jupiter.api.Test;

class ExternalPythonAnalysisEngineTest {

    @Test
    void negotiatesVersionedCapabilityWithoutClaimingStructuralAnalysis() {
        var engine = engine("normal", policy(Duration.ofSeconds(2), 64 * 1024));

        var capability = engine.capability();

        assertTrue(capability.available());
        assertFalse(capability.structuralAnalysisAvailable());
        assertTrue(capability.isolatedFromProjectExecution());
        assertEquals("3.12.4", capability.identity().runtimeVersion());
    }

    @Test
    void decodesStableUnsupportedAnalysisResponse() {
        var engine = engine("normal", policy(Duration.ofSeconds(2), 64 * 1024));
        var request = new PythonAnalysisRequest(
                "req-normal",
                Path.of(".").toAbsolutePath().normalize(),
                SourceLanguageVersion.hinted(SourceLanguage.PYTHON, "3.12"),
                List.of(),
                PythonEngineLimits.defaults());

        var result = engine.analyze(request);

        assertEquals(PythonAnalysisStatus.UNSUPPORTED, result.status());
        assertEquals("req-normal", result.requestId());
    }

    @Test
    void timeoutIsBoundedAndReportedWithStableReason() {
        var engine = engine("hang", policy(Duration.ofMillis(120), 64 * 1024));
        var request = request("req-timeout");

        var exception = assertThrows(PythonEngineExecutionException.class, () -> engine.analyze(request));

        assertEquals(PythonEngineFailureReason.TIMEOUT, exception.reason());
    }

    @Test
    void stdoutLimitTerminatesWorkerAndReportsStableReason() {
        var engine = engine("large", policy(Duration.ofSeconds(2), 1024));

        var exception = assertThrows(PythonEngineExecutionException.class, () -> engine.analyze(request("req-large")));

        assertEquals(PythonEngineFailureReason.STDOUT_LIMIT, exception.reason());
    }

    private static ExternalPythonAnalysisEngine engine(String mode, PythonEngineExecutionPolicy policy) {
        PythonRuntime runtime = new PythonRuntime(
                List.of(javaExecutable(), "-cp", System.getProperty("java.class.path"), FakeWorkerMain.class.getName(), mode),
                "3.12.4",
                PythonRuntimeOrigin.EXPLICIT_OVERRIDE,
                PythonRuntimeTrust.USER_CONFIGURED);
        PythonRuntimeLocator locator = () -> Optional.of(runtime);
        return new ExternalPythonAnalysisEngine(locator, policy, new PythonEngineProtocolJsonCodec());
    }

    private static PythonAnalysisRequest request(String id) {
        return new PythonAnalysisRequest(
                id,
                Path.of(".").toAbsolutePath().normalize(),
                SourceLanguageVersion.hinted(SourceLanguage.PYTHON, "3.12"),
                List.of(),
                PythonEngineLimits.defaults());
    }

    private static PythonEngineExecutionPolicy policy(Duration timeout, long stdoutBytes) {
        return new PythonEngineExecutionPolicy(
                timeout,
                Duration.ofSeconds(1),
                100,
                1024 * 1024,
                1024 * 1024,
                stdoutBytes,
                64 * 1024,
                true,
                true);
    }

    private static String javaExecutable() {
        String executable = System.getProperty("os.name", "").toLowerCase().contains("win") ? "java.exe" : "java";
        return Path.of(System.getProperty("java.home"), "bin", executable).toString();
    }

    public static final class FakeWorkerMain {
        public static void main(String[] args) throws Exception {
            String mode = args.length == 0 ? "normal" : args[0];
            if (mode.equals("hang")) {
                Thread.sleep(5_000);
                return;
            }
            if (mode.equals("large")) {
                System.out.print("x".repeat(8_000));
                return;
            }
            String request = new String(System.in.readAllBytes(), java.nio.charset.StandardCharsets.UTF_8);
            String requestId = extract(request, "requestId", "unknown");
            boolean capability = request.contains("\"operation\":\"capabilities\"");
            if (capability) {
                System.out.print("{\"schemaVersion\":1,\"protocolVersion\":\"1.0\",\"requestId\":\"" + requestId
                        + "\",\"engine\":{\"id\":\"dms-python-engine\",\"version\":\"1.0\",\"runtimeVersion\":\"3.12.4\"},"
                        + "\"capability\":{\"available\":true,\"structuralAnalysisAvailable\":false,"
                        + "\"minimumLanguageVersion\":\"\",\"maximumLanguageVersion\":\"\","
                        + "\"features\":[\"versioned-protocol-v1\"],\"projectExecutionAllowed\":false,"
                        + "\"projectImportsAllowed\":false,\"findings\":[]}}");
                return;
            }
            System.out.print("{\"schemaVersion\":1,\"protocolVersion\":\"1.0\",\"requestId\":\"" + requestId
                    + "\",\"engine\":{\"id\":\"dms-python-engine\",\"version\":\"1.0\",\"runtimeVersion\":\"3.12.4\"},"
                    + "\"status\":\"UNSUPPORTED\",\"diagnostics\":[],\"payload\":{\"types\":[],\"relations\":[]}}");
        }

        private static String extract(String json, String key, String fallback) {
            String marker = "\"" + key + "\":\"";
            int start = json.indexOf(marker);
            if (start < 0) return fallback;
            start += marker.length();
            int end = json.indexOf('"', start);
            return end < 0 ? fallback : json.substring(start, end);
        }
    }
}
