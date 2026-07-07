package com.marcosmoreira.domainmodelstudio.infrastructure.sourcecode.typescript.compilerapi;

import com.marcosmoreira.domainmodelstudio.application.sourcecode.ParsedCodeProject;
import com.marcosmoreira.domainmodelstudio.application.sourcecode.SourceCodeParseRequest;
import com.marcosmoreira.domainmodelstudio.application.sourcecode.SourceFileCandidate;
import java.io.IOException;
import java.io.InputStream;
import java.io.OutputStream;
import java.nio.charset.StandardCharsets;
import java.nio.file.Files;
import java.nio.file.Path;
import java.util.List;
import java.util.concurrent.ExecutionException;
import java.util.concurrent.ExecutorService;
import java.util.concurrent.Executors;
import java.util.concurrent.Future;
import java.util.concurrent.TimeUnit;
import java.util.concurrent.TimeoutException;

/** Ejecuta el analizador Node.js empaquetado bajo una política explícita de recursos y transforma su protocolo JSON. */
final class TypeScriptCompilerApiAnalyzer {
    private static volatile Path cachedScript;
    private final TypeScriptCompilerApiJsonMapper mapper = new TypeScriptCompilerApiJsonMapper();
    private final TypeScriptCompilerApiExecutionPolicy policy;
    private final TypeScriptDeclarationCoherenceSettings declarationCoherence;
    private final TypeScriptIncrementalBuildGraphSettings incrementalBuildGraph;
    private final TypeScriptTransitiveInvalidationSettings transitiveInvalidation;

    TypeScriptCompilerApiAnalyzer() {
        this(TypeScriptCompilerApiExecutionPolicy.fromSystem(), TypeScriptDeclarationCoherenceSettings.fromSystem(),
                TypeScriptIncrementalBuildGraphSettings.fromSystem(),
                TypeScriptTransitiveInvalidationSettings.fromSystem());
    }

    TypeScriptCompilerApiAnalyzer(TypeScriptCompilerApiExecutionPolicy policy) {
        this(policy, TypeScriptDeclarationCoherenceSettings.fromSystem(),
                TypeScriptIncrementalBuildGraphSettings.fromSystem(),
                TypeScriptTransitiveInvalidationSettings.fromSystem());
    }

    TypeScriptCompilerApiAnalyzer(
            TypeScriptCompilerApiExecutionPolicy policy,
            TypeScriptDeclarationCoherenceSettings declarationCoherence
    ) {
        this(policy, declarationCoherence, TypeScriptIncrementalBuildGraphSettings.fromSystem(),
                TypeScriptTransitiveInvalidationSettings.fromSystem());
    }

    TypeScriptCompilerApiAnalyzer(
            TypeScriptCompilerApiExecutionPolicy policy,
            TypeScriptDeclarationCoherenceSettings declarationCoherence,
            TypeScriptIncrementalBuildGraphSettings incrementalBuildGraph
    ) {
        this(policy, declarationCoherence, incrementalBuildGraph,
                TypeScriptTransitiveInvalidationSettings.fromSystem());
    }

    TypeScriptCompilerApiAnalyzer(
            TypeScriptCompilerApiExecutionPolicy policy,
            TypeScriptDeclarationCoherenceSettings declarationCoherence,
            TypeScriptIncrementalBuildGraphSettings incrementalBuildGraph,
            TypeScriptTransitiveInvalidationSettings transitiveInvalidation
    ) {
        this.policy = policy == null ? TypeScriptCompilerApiExecutionPolicy.defaults() : policy;
        this.declarationCoherence = declarationCoherence == null
                ? TypeScriptDeclarationCoherenceSettings.defaults()
                : declarationCoherence;
        this.incrementalBuildGraph = incrementalBuildGraph == null
                ? TypeScriptIncrementalBuildGraphSettings.defaults()
                : incrementalBuildGraph;
        this.transitiveInvalidation = transitiveInvalidation == null
                ? TypeScriptTransitiveInvalidationSettings.defaults()
                : transitiveInvalidation;
    }

    ParsedCodeProject analyze(TypeScriptCompilerApiRuntime runtime, SourceCodeParseRequest request) {
        if (runtime == null || !runtime.executionAllowed()) {
            throw new TypeScriptCompilerApiExecutionException(
                    TypeScriptCompilerApiFailureReason.START_FAILURE,
                    "La política de confianza no permite ejecutar el runtime TypeScript seleccionado.");
        }
        if (request.files().size() > policy.maxFiles()) {
            throw new TypeScriptCompilerApiExecutionException(
                    TypeScriptCompilerApiFailureReason.FILE_LIMIT,
                    "El análisis solicita " + request.files().size() + " archivos y excede el límite de "
                            + policy.maxFiles() + ".");
        }

        byte[] requestBytes = requestJson(runtime, request).getBytes(StandardCharsets.UTF_8);
        if (requestBytes.length > policy.maxRequestBytes()) {
            throw new TypeScriptCompilerApiExecutionException(
                    TypeScriptCompilerApiFailureReason.REQUEST_LIMIT,
                    "La solicitud al Compiler API ocupa " + requestBytes.length + " bytes y excede el límite de "
                            + policy.maxRequestBytes() + ".");
        }

        Path script = materializeScript();
        Process process = null;
        ExecutorService readers = Executors.newFixedThreadPool(2);
        Future<byte[]> stdout = null;
        Future<byte[]> stderr = null;
        try {
            ProcessBuilder builder = new ProcessBuilder(
                    runtime.nodeExecutable(),
                    "--max-old-space-size=" + policy.maxOldSpaceMb(),
                    script.toString()
            );
            if (Files.isDirectory(request.sourceRoot().path())) {
                builder.directory(request.sourceRoot().path().toFile());
            }
            if (policy.sanitizeEnvironment()) {
                TypeScriptExternalProcessSupport.sanitizeEnvironment(builder.environment());
            }
            process = builder.start();
            Process running = process;
            stdout = readers.submit(() -> TypeScriptExternalProcessSupport.readBounded(
                    running.getInputStream(), policy.maxStdoutBytes(),
                    TypeScriptCompilerApiFailureReason.STDOUT_LIMIT,
                    () -> TypeScriptExternalProcessSupport.terminate(running, policy.terminateDescendants())));
            stderr = readers.submit(() -> TypeScriptExternalProcessSupport.readBounded(
                    running.getErrorStream(), policy.maxStderrBytes(),
                    TypeScriptCompilerApiFailureReason.STDERR_LIMIT,
                    () -> TypeScriptExternalProcessSupport.terminate(running, policy.terminateDescendants())));

            try (OutputStream input = running.getOutputStream()) {
                input.write(requestBytes);
            }

            boolean completed = running.waitFor(policy.timeout().toMillis(), TimeUnit.MILLISECONDS);
            if (!completed) {
                TypeScriptExternalProcessSupport.terminate(running, policy.terminateDescendants());
                cancel(stdout);
                cancel(stderr);
                throw new TypeScriptCompilerApiExecutionException(
                        TypeScriptCompilerApiFailureReason.TIMEOUT,
                        "El análisis TypeScript Compiler API excedió " + policy.timeout().toMillis() + " ms.");
            }

            String output = new String(get(stdout), StandardCharsets.UTF_8);
            String errorOutput = new String(get(stderr), StandardCharsets.UTF_8).strip();
            if (output.isBlank()) {
                throw new TypeScriptCompilerApiExecutionException(
                        TypeScriptCompilerApiFailureReason.EMPTY_OUTPUT,
                        "El proceso TypeScript Compiler API no produjo JSON. " + compact(errorOutput, 600));
            }

            Object parsed;
            try {
                parsed = CompilerApiJsonParser.parse(output);
            } catch (RuntimeException exception) {
                throw new TypeScriptCompilerApiExecutionException(
                        TypeScriptCompilerApiFailureReason.INVALID_PROTOCOL,
                        "La salida del proceso TypeScript no cumple el protocolo JSON esperado.", exception);
            }

            ParsedCodeProject project;
            try {
                project = mapper.map(request, parsed);
            } catch (RuntimeException exception) {
                throw new TypeScriptCompilerApiExecutionException(
                        TypeScriptCompilerApiFailureReason.INVALID_PROTOCOL,
                        "El JSON del Compiler API no pudo convertirse al modelo neutral.", exception);
            }
            if (running.exitValue() != 0 && project.warnings().isEmpty()) {
                throw new TypeScriptCompilerApiExecutionException(
                        TypeScriptCompilerApiFailureReason.PROCESS_EXIT,
                        "El proceso TypeScript Compiler API terminó con código " + running.exitValue()
                                + ". " + compact(errorOutput, 600));
            }
            return project;
        } catch (IOException exception) {
            throw new TypeScriptCompilerApiExecutionException(
                    TypeScriptCompilerApiFailureReason.START_FAILURE,
                    "No se pudo iniciar Node.js para TypeScript Compiler API: " + exception.getMessage(), exception);
        } catch (InterruptedException exception) {
            Thread.currentThread().interrupt();
            throw new TypeScriptCompilerApiExecutionException(
                    TypeScriptCompilerApiFailureReason.CANCELLED,
                    "El análisis TypeScript Compiler API fue cancelado/interrumpido.", exception);
        } finally {
            cancel(stdout);
            cancel(stderr);
            if (process != null) {
                TypeScriptExternalProcessSupport.terminate(process, policy.terminateDescendants());
            }
            readers.shutdownNow();
            try {
                readers.awaitTermination(2, TimeUnit.SECONDS);
            } catch (InterruptedException exception) {
                Thread.currentThread().interrupt();
            }
        }
    }

    private static byte[] get(Future<byte[]> future) {
        if (future == null) return new byte[0];
        try {
            return future.get(5, TimeUnit.SECONDS);
        } catch (InterruptedException exception) {
            Thread.currentThread().interrupt();
            throw new TypeScriptCompilerApiExecutionException(
                    TypeScriptCompilerApiFailureReason.CANCELLED,
                    "La lectura del proceso TypeScript fue interrumpida.", exception);
        } catch (ExecutionException exception) {
            Throwable cause = exception.getCause();
            if (cause instanceof TypeScriptCompilerApiExecutionException typed) throw typed;
            throw new TypeScriptCompilerApiExecutionException(
                    TypeScriptCompilerApiFailureReason.OUTPUT_READ_FAILURE,
                    "No se pudo leer la salida del proceso TypeScript.", cause == null ? exception : cause);
        } catch (TimeoutException exception) {
            throw new TypeScriptCompilerApiExecutionException(
                    TypeScriptCompilerApiFailureReason.OUTPUT_READ_FAILURE,
                    "La salida del proceso TypeScript no se cerró a tiempo.", exception);
        }
    }

    private static void cancel(Future<?> future) {
        if (future != null && !future.isDone()) future.cancel(true);
    }

    private String requestJson(TypeScriptCompilerApiRuntime runtime, SourceCodeParseRequest request) {
        StringBuilder out = new StringBuilder();
        out.append('{')
                .append("\"compilerModulePath\":").append(json(runtime.compilerModulePath().toString())).append(',')
                .append("\"sourceRoot\":").append(json(request.sourceRoot().path().toString())).append(',')
                .append("\"declarationCoherencePolicy\":").append(json(declarationCoherence.policy().name())).append(',')
                .append("\"declarationFreshnessToleranceMillis\":").append(declarationCoherence.freshnessToleranceMillis()).append(',')
                .append("\"incrementalBuildGraphEnabled\":").append(incrementalBuildGraph.enabled()).append(',')
                .append("\"maxBuildInfoBytes\":").append(incrementalBuildGraph.maxBuildInfoBytes()).append(',')
                .append("\"requireBuildInfoCompilerVersionMatch\":").append(incrementalBuildGraph.requireCompilerVersionMatch()).append(',')
                .append("\"transitiveInvalidationEnabled\":").append(transitiveInvalidation.enabled()).append(',')
                .append("\"maxTransitiveAffectedFiles\":").append(transitiveInvalidation.maxAffectedFiles()).append(',')
                .append("\"maxAffectedPathMetadata\":").append(transitiveInvalidation.maxAffectedPathMetadata()).append(',')
                .append("\"files\":[");
        boolean first = true;
        for (SourceFileCandidate file : request.files()) {
            if (!first) out.append(',');
            first = false;
            out.append('{')
                    .append("\"absolutePath\":").append(json(file.absolutePath().toString())).append(',')
                    .append("\"relativePath\":").append(json(file.relativePath().toString()))
                    .append('}');
        }
        out.append("]}");
        return out.toString();
    }

    private static String json(String value) {
        String text = value == null ? "" : value;
        StringBuilder out = new StringBuilder(text.length() + 8).append('"');
        for (int index = 0; index < text.length(); index++) {
            char current = text.charAt(index);
            switch (current) {
                case '"' -> out.append("\\\"");
                case '\\' -> out.append("\\\\");
                case '\b' -> out.append("\\b");
                case '\f' -> out.append("\\f");
                case '\n' -> out.append("\\n");
                case '\r' -> out.append("\\r");
                case '\t' -> out.append("\\t");
                default -> {
                    if (current < 0x20) out.append(String.format("\\u%04x", (int) current));
                    else out.append(current);
                }
            }
        }
        return out.append('"').toString();
    }

    private static Path materializeScript() {
        Path existing = cachedScript;
        if (existing != null && Files.isRegularFile(existing)) return existing;
        synchronized (TypeScriptCompilerApiAnalyzer.class) {
            existing = cachedScript;
            if (existing != null && Files.isRegularFile(existing)) return existing;
            try (InputStream input = TypeScriptCompilerApiAnalyzer.class.getResourceAsStream(
                    "/sourcecode/typescript/dms-typescript-compiler-api.cjs")) {
                if (input == null) {
                    throw new TypeScriptCompilerApiExecutionException(
                            TypeScriptCompilerApiFailureReason.START_FAILURE,
                            "No se encontró el recurso del backend TypeScript Compiler API.");
                }
                Path temp = Files.createTempFile("dms-typescript-compiler-api-", ".cjs");
                Files.copy(input, temp, java.nio.file.StandardCopyOption.REPLACE_EXISTING);
                temp.toFile().deleteOnExit();
                cachedScript = temp;
                return temp;
            } catch (IOException exception) {
                throw new TypeScriptCompilerApiExecutionException(
                        TypeScriptCompilerApiFailureReason.START_FAILURE,
                        "No se pudo materializar el backend TypeScript Compiler API.", exception);
            }
        }
    }

    private static String compact(String value, int max) {
        String normalized = value == null ? "" : value.replaceAll("\\s+", " ").strip();
        return normalized.length() <= max ? normalized : normalized.substring(0, Math.max(1, max - 3)) + "...";
    }
}
