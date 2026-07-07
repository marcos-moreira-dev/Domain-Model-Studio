package com.marcosmoreira.domainmodelstudio.infrastructure.sourcecode.python;

import com.marcosmoreira.domainmodelstudio.application.sourcecode.python.PythonVersion;
import java.io.IOException;
import java.nio.charset.StandardCharsets;
import java.util.ArrayList;
import java.util.LinkedHashSet;
import java.util.List;
import java.util.Optional;
import java.util.Set;
import java.util.concurrent.TimeUnit;

/** Descubre Python de forma conservadora; nunca busca ni activa virtualenvs del proyecto. */
public final class DefaultPythonRuntimeLocator implements PythonRuntimeLocator {
    private final PythonEngineExecutionPolicy policy;

    public DefaultPythonRuntimeLocator() {
        this(PythonEngineExecutionPolicy.defaults());
    }

    public DefaultPythonRuntimeLocator(PythonEngineExecutionPolicy policy) {
        this.policy = policy == null ? PythonEngineExecutionPolicy.defaults() : policy;
    }

    @Override
    public Optional<PythonRuntime> locate() {
        String explicit = firstNonBlank(
                System.getProperty("dms.python.executable"),
                System.getenv("DMS_PYTHON_EXECUTABLE"));
        if (!explicit.isBlank()) {
            Optional<PythonRuntime> runtime = probe(
                    List.of(explicit), PythonRuntimeOrigin.EXPLICIT_OVERRIDE, PythonRuntimeTrust.USER_CONFIGURED);
            if (runtime.isPresent()) return runtime;
        }

        for (Candidate candidate : candidates()) {
            Optional<PythonRuntime> runtime = probe(candidate.command(), candidate.origin(), PythonRuntimeTrust.SYSTEM_DISCOVERED);
            if (runtime.isPresent()) return runtime;
        }
        return Optional.empty();
    }

    private Optional<PythonRuntime> probe(
            List<String> prefix,
            PythonRuntimeOrigin origin,
            PythonRuntimeTrust trust
    ) {
        Process process = null;
        try {
            List<String> command = new ArrayList<>(prefix);
            command.add("-I");
            command.add("-S");
            command.add("--version");
            ProcessBuilder builder = new ProcessBuilder(command).redirectErrorStream(true);
            if (policy.sanitizeEnvironment()) PythonExternalProcessSupport.sanitizeEnvironment(builder.environment());
            process = builder.start();
            boolean completed = process.waitFor(policy.probeTimeout().toMillis(), TimeUnit.MILLISECONDS);
            if (!completed) {
                PythonExternalProcessSupport.terminate(process, policy.terminateDescendants());
                return Optional.empty();
            }
            String output = new String(process.getInputStream().readNBytes(1024), StandardCharsets.UTF_8).strip();
            if (process.exitValue() != 0) return Optional.empty();
            String version = output.replaceFirst("(?i)^Python\\s+", "").strip();
            return PythonVersion.parse(version).isPresent()
                    ? Optional.of(new PythonRuntime(prefix, version, origin, trust))
                    : Optional.empty();
        } catch (IOException | InterruptedException | RuntimeException exception) {
            if (exception instanceof InterruptedException) Thread.currentThread().interrupt();
            return Optional.empty();
        } finally {
            if (process != null && process.isAlive()) {
                PythonExternalProcessSupport.terminate(process, policy.terminateDescendants());
            }
        }
    }

    private static List<Candidate> candidates() {
        Set<List<String>> unique = new LinkedHashSet<>();
        if (isWindows()) unique.add(List.of("py", "-3"));
        unique.add(List.of("python3"));
        unique.add(List.of("python"));
        return unique.stream().map(command -> new Candidate(
                command,
                command.getFirst().equals("py") ? PythonRuntimeOrigin.WINDOWS_LAUNCHER : PythonRuntimeOrigin.SYSTEM_DISCOVERY))
                .toList();
    }

    private static boolean isWindows() {
        return System.getProperty("os.name", "").toLowerCase().contains("win");
    }

    private static String firstNonBlank(String... values) {
        for (String value : values == null ? new String[0] : values) {
            if (value != null && !value.isBlank()) return value.strip();
        }
        return "";
    }

    private record Candidate(List<String> command, PythonRuntimeOrigin origin) {
    }
}
