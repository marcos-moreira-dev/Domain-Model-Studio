package com.marcosmoreira.domainmodelstudio.infrastructure.sourcecode.python;

import com.marcosmoreira.domainmodelstudio.application.sourcecode.python.PythonAnalysisEnginePort;
import com.marcosmoreira.domainmodelstudio.application.sourcecode.python.PythonAnalysisRequest;
import com.marcosmoreira.domainmodelstudio.application.sourcecode.python.PythonAnalysisResult;
import com.marcosmoreira.domainmodelstudio.application.sourcecode.python.PythonEngineCapability;
import com.marcosmoreira.domainmodelstudio.application.sourcecode.python.PythonEngineIdentity;
import com.marcosmoreira.domainmodelstudio.application.sourcecode.python.PythonEngineProtocol;
import java.io.IOException;
import java.io.InputStream;
import java.io.OutputStream;
import java.nio.charset.StandardCharsets;
import java.nio.file.Files;
import java.nio.file.Path;
import java.util.ArrayList;
import java.util.List;
import java.util.Optional;
import java.util.Set;
import java.util.concurrent.ExecutionException;
import java.util.concurrent.ExecutorService;
import java.util.concurrent.Executors;
import java.util.concurrent.Future;
import java.util.concurrent.TimeUnit;
import java.util.concurrent.TimeoutException;

/** Cliente del worker Python embebido, aislado y limitado por proceso. */
public final class ExternalPythonAnalysisEngine implements PythonAnalysisEnginePort {
    private static volatile Path cachedWorkerScript;

    private final PythonRuntimeLocator runtimeLocator;
    private final PythonEngineExecutionPolicy policy;
    private final PythonEngineProtocolJsonCodec codec;
    private volatile PythonEngineCapability cachedCapability;
    private volatile PythonRuntime cachedRuntime;

    public ExternalPythonAnalysisEngine() {
        this(new DefaultPythonRuntimeLocator(), PythonEngineExecutionPolicy.defaults(), new PythonEngineProtocolJsonCodec());
    }

    public ExternalPythonAnalysisEngine(
            PythonRuntimeLocator runtimeLocator,
            PythonEngineExecutionPolicy policy,
            PythonEngineProtocolJsonCodec codec
    ) {
        this.runtimeLocator = runtimeLocator == null ? new DefaultPythonRuntimeLocator() : runtimeLocator;
        this.policy = policy == null ? PythonEngineExecutionPolicy.defaults() : policy;
        this.codec = codec == null ? new PythonEngineProtocolJsonCodec() : codec;
    }

    @Override
    public PythonEngineCapability capability() {
        PythonEngineCapability existing = cachedCapability;
        if (existing != null) return existing;
        synchronized (this) {
            existing = cachedCapability;
            if (existing != null) return existing;
            cachedCapability = probeCapability();
            return cachedCapability;
        }
    }

    @Override
    public PythonAnalysisResult analyze(PythonAnalysisRequest request) {
        if (request == null) throw new IllegalArgumentException("La solicitud Python no puede ser nula.");
        validatePolicyLimits(request);
        PythonRuntime runtime = runtimeOrThrow();
        String encoded = codec.analysisRequest(request);
        if (encoded.getBytes(StandardCharsets.UTF_8).length > policy.maxRequestBytes()) {
            throw new PythonEngineExecutionException(
                    PythonEngineFailureReason.REQUEST_LIMIT,
                    "La solicitud del worker Python supera maxRequestBytes.");
        }
        String response = execute(runtime, encoded);
        PythonAnalysisResult result = codec.decodeAnalysisResult(response);
        if (!result.requestId().equals(request.requestId())) {
            throw new PythonEngineExecutionException(
                    PythonEngineFailureReason.INVALID_PROTOCOL,
                    "El worker Python respondió con un requestId distinto.");
        }
        return result;
    }

    private PythonEngineCapability probeCapability() {
        Optional<PythonRuntime> runtime = locateAndCacheRuntime();
        if (runtime.isEmpty()) return unavailableCapability("No se encontró Python mediante configuración o discovery del sistema.");
        try {
            String response = execute(runtime.orElseThrow(), codec.capabilitiesRequest("capability-probe"));
            PythonEngineCapability capability = codec.decodeCapability(response);
            if (!capability.identity().protocolCompatible()) {
                return unavailableCapability("El worker Python respondió con protocolo incompatible.");
            }
            return capability;
        } catch (RuntimeException exception) {
            String detail = exception.getMessage() == null ? exception.getClass().getSimpleName() : exception.getMessage();
            return unavailableCapability("No se pudo negociar capacidades del worker Python: " + detail);
        }
    }


    private PythonRuntime runtimeOrThrow() {
        return locateAndCacheRuntime().orElseThrow(() -> new PythonEngineExecutionException(
                PythonEngineFailureReason.RUNTIME_UNAVAILABLE,
                "No se encontró un runtime Python aislado para ejecutar el worker."));
    }

    private Optional<PythonRuntime> locateAndCacheRuntime() {
        PythonRuntime existing = cachedRuntime;
        if (existing != null) {
            return Optional.of(existing);
        }
        synchronized (this) {
            existing = cachedRuntime;
            if (existing != null) {
                return Optional.of(existing);
            }
            Optional<PythonRuntime> located = runtimeLocator.locate();
            located.ifPresent(runtime -> cachedRuntime = runtime);
            return located;
        }
    }

    private String execute(PythonRuntime runtime, String requestJson) {
        Process process = null;
        ExecutorService readers = Executors.newFixedThreadPool(2);
        Future<byte[]> stdout = null;
        Future<byte[]> stderr = null;
        try {
            List<String> command = new ArrayList<>(runtime.commandPrefix());
            command.add("-I");
            command.add("-S");
            command.add("-B");
            command.add(materializeWorkerScript().toString());
            ProcessBuilder builder = new ProcessBuilder(command);
            builder.directory(Path.of(System.getProperty("java.io.tmpdir", ".")).toFile());
            if (policy.sanitizeEnvironment()) PythonExternalProcessSupport.sanitizeEnvironment(builder.environment());
            process = builder.start();
            Process running = process;
            stdout = readers.submit(() -> PythonExternalProcessSupport.readBounded(
                    running.getInputStream(), policy.maxStdoutBytes(), PythonEngineFailureReason.STDOUT_LIMIT,
                    () -> PythonExternalProcessSupport.terminate(running, policy.terminateDescendants())));
            stderr = readers.submit(() -> PythonExternalProcessSupport.readBounded(
                    running.getErrorStream(), policy.maxStderrBytes(), PythonEngineFailureReason.STDERR_LIMIT,
                    () -> PythonExternalProcessSupport.terminate(running, policy.terminateDescendants())));

            try (OutputStream input = running.getOutputStream()) {
                input.write(requestJson.getBytes(StandardCharsets.UTF_8));
            }

            boolean completed = running.waitFor(policy.timeout().toMillis(), TimeUnit.MILLISECONDS);
            if (!completed) {
                PythonExternalProcessSupport.terminate(running, policy.terminateDescendants());
                cancel(stdout);
                cancel(stderr);
                throw new PythonEngineExecutionException(
                        PythonEngineFailureReason.TIMEOUT,
                        "El worker Python excedió " + policy.timeout().toMillis() + " ms.");
            }

            String output = new String(get(stdout), StandardCharsets.UTF_8);
            String errorOutput = new String(get(stderr), StandardCharsets.UTF_8).strip();
            if (output.isBlank()) {
                throw new PythonEngineExecutionException(
                        PythonEngineFailureReason.EMPTY_OUTPUT,
                        "El worker Python no produjo JSON. " + compact(errorOutput, 600));
            }
            if (running.exitValue() != 0) {
                throw new PythonEngineExecutionException(
                        PythonEngineFailureReason.PROCESS_EXIT,
                        "El worker Python terminó con código " + running.exitValue() + ". " + compact(errorOutput, 600));
            }
            return output;
        } catch (IOException exception) {
            throw new PythonEngineExecutionException(
                    PythonEngineFailureReason.START_FAILURE,
                    "No se pudo iniciar el worker Python: " + exception.getMessage(), exception);
        } catch (InterruptedException exception) {
            Thread.currentThread().interrupt();
            throw new PythonEngineExecutionException(
                    PythonEngineFailureReason.CANCELLED,
                    "El worker Python fue interrumpido.", exception);
        } finally {
            cancel(stdout);
            cancel(stderr);
            if (process != null && process.isAlive()) {
                PythonExternalProcessSupport.terminate(process, policy.terminateDescendants());
            }
            readers.shutdownNow();
        }
    }

    private void validatePolicyLimits(PythonAnalysisRequest request) {
        if (request.files().size() > policy.maxFiles()) {
            throw new PythonEngineExecutionException(PythonEngineFailureReason.REQUEST_LIMIT,
                    "La solicitud Python supera maxFiles.");
        }
        long total = request.files().stream().mapToLong(file -> file.sizeBytes()).sum();
        if (total > policy.maxTotalSourceBytes()) {
            throw new PythonEngineExecutionException(PythonEngineFailureReason.REQUEST_LIMIT,
                    "La solicitud Python supera maxTotalSourceBytes.");
        }
    }

    private static byte[] get(Future<byte[]> future) {
        if (future == null) return new byte[0];
        try {
            return future.get(5, TimeUnit.SECONDS);
        } catch (InterruptedException exception) {
            Thread.currentThread().interrupt();
            throw new PythonEngineExecutionException(PythonEngineFailureReason.CANCELLED,
                    "La lectura del worker Python fue interrumpida.", exception);
        } catch (ExecutionException exception) {
            Throwable cause = exception.getCause();
            if (cause instanceof PythonEngineExecutionException typed) throw typed;
            throw new PythonEngineExecutionException(PythonEngineFailureReason.OUTPUT_READ_FAILURE,
                    "No se pudo leer la salida del worker Python.", cause == null ? exception : cause);
        } catch (TimeoutException exception) {
            throw new PythonEngineExecutionException(PythonEngineFailureReason.OUTPUT_READ_FAILURE,
                    "La salida del worker Python no se cerró a tiempo.", exception);
        }
    }

    private static void cancel(Future<?> future) {
        if (future != null && !future.isDone()) future.cancel(true);
    }

    private static Path materializeWorkerScript() {
        Path existing = cachedWorkerScript;
        if (existing != null && Files.isRegularFile(existing)) return existing;
        synchronized (ExternalPythonAnalysisEngine.class) {
            existing = cachedWorkerScript;
            if (existing != null && Files.isRegularFile(existing)) return existing;
            try (InputStream input = ExternalPythonAnalysisEngine.class.getResourceAsStream(
                    "/sourcecode/python/dms-python-engine-v1.py")) {
                if (input == null) throw new PythonEngineExecutionException(
                        PythonEngineFailureReason.START_FAILURE,
                        "No se encontró el recurso del worker Python v1.");
                Path temp = Files.createTempFile("dms-python-engine-v1-", ".py");
                Files.copy(input, temp, java.nio.file.StandardCopyOption.REPLACE_EXISTING);
                temp.toFile().deleteOnExit();
                cachedWorkerScript = temp;
                return temp;
            } catch (IOException exception) {
                throw new PythonEngineExecutionException(PythonEngineFailureReason.START_FAILURE,
                        "No se pudo materializar el worker Python v1.", exception);
            }
        }
    }

    private static PythonEngineCapability unavailableCapability(String finding) {
        return new PythonEngineCapability(
                new PythonEngineIdentity(PythonEngineProtocol.ENGINE_ID, "unavailable", "",
                        PythonEngineProtocol.PROTOCOL_VERSION, PythonEngineProtocol.SCHEMA_VERSION),
                false,
                false,
                "",
                "",
                Set.of("versioned-protocol-v1", "no-project-execution"),
                false,
                false,
                List.of(finding));
    }

    private static String compact(String value, int max) {
        String normalized = value == null ? "" : value.replaceAll("\\s+", " ").strip();
        return normalized.length() <= max ? normalized : normalized.substring(0, Math.max(1, max - 3)) + "...";
    }
}
