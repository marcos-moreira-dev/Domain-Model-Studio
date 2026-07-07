package com.marcosmoreira.domainmodelstudio.infrastructure.sourcecode.java;

import com.marcosmoreira.domainmodelstudio.application.sourcecode.ParsedCodeProject;
import com.marcosmoreira.domainmodelstudio.application.sourcecode.SourceCodeParseRequest;
import com.marcosmoreira.domainmodelstudio.application.sourcecode.SourceFileCandidate;
import com.marcosmoreira.domainmodelstudio.application.sourcecode.SourceLanguage;
import com.marcosmoreira.domainmodelstudio.application.sourcecode.capability.SourceCodeParserCapability;
import com.marcosmoreira.domainmodelstudio.infrastructure.sourcecode.java.toolchain.JavaToolchain;
import com.marcosmoreira.domainmodelstudio.infrastructure.sourcecode.java.toolchain.JavaToolchainExecutionPolicy;
import java.io.ByteArrayOutputStream;
import java.io.IOException;
import java.io.InputStream;
import java.nio.charset.StandardCharsets;
import java.nio.file.Files;
import java.nio.file.Path;
import java.util.ArrayList;
import java.util.List;
import java.util.concurrent.TimeUnit;

/** Ejecuta el AST real del JDK seleccionado en un proceso aislado. */
final class JavaExternalToolchainParser {
    private final JavaToolchainExecutionPolicy policy;

    JavaExternalToolchainParser() {
        this(JavaToolchainExecutionPolicy.defaults());
    }

    JavaExternalToolchainParser(JavaToolchainExecutionPolicy policy) {
        this.policy = policy == null ? JavaToolchainExecutionPolicy.defaults() : policy;
    }

    ParsedCodeProject parse(JavaToolchain toolchain,
                            SourceCodeParseRequest request,
                            SourceCodeParserCapability capability) {
        return parse(toolchain, request, capability, false);
    }

    ParsedCodeProject parse(JavaToolchain toolchain,
                            SourceCodeParseRequest request,
                            SourceCodeParserCapability capability,
                            boolean previewEnabled) {
        Path tempDirectory = null;
        try {
            tempDirectory = Files.createTempDirectory("dms-java-toolchain-");
            Path input = tempDirectory.resolve("request.json");
            Path output = tempDirectory.resolve("response.json");
            List<JavaExternalToolchainWorker.WorkerFile> files = request.files().stream()
                    .filter(file -> file.language() == SourceLanguage.JAVA)
                    .map(file -> new JavaExternalToolchainWorker.WorkerFile(
                            file.absolutePath().toString(), file.relativePath().toString()))
                    .toList();
            JavaExternalToolchainWorker.WorkerRequest workerRequest =
                    new JavaExternalToolchainWorker.WorkerRequest(
                            request.sourceRoot().id(), request.sourceRoot().displayName(),
                            request.sourceRoot().path().toString(), request.sourceRoot().kind(),
                            request.languageVersion().versionHint(), request.languageVersion().strict(),
                            capability.effectiveVersion(), previewEnabled,
                            request.sourceRoot().languageVersions(), files);
            Files.writeString(input, JavaToolchainJsonCodec.toJson(workerRequest), StandardCharsets.UTF_8);

            List<String> command = workerCommand(toolchain, input, output);
            ProcessBuilder builder = new ProcessBuilder(command);
            sanitizeJavaEnvironment(builder.environment());
            Process process = builder.start();
            StreamCapture stdout = StreamCapture.start(process.getInputStream(), policy.maxStdoutBytes());
            StreamCapture stderr = StreamCapture.start(process.getErrorStream(), policy.maxStderrBytes());
            boolean finished = process.waitFor(policy.timeout().toMillis(), TimeUnit.MILLISECONDS);
            if (!finished) {
                destroyTree(process);
                throw new IllegalStateException("Timeout del worker Java externo tras " + policy.timeout());
            }
            stdout.await();
            stderr.await();
            if (stdout.exceeded()) {
                throw new IllegalStateException("El worker Java externo excedió el límite de stdout.");
            }
            if (stderr.exceeded()) {
                throw new IllegalStateException("El worker Java externo excedió el límite de stderr.");
            }
            if (process.exitValue() != 0) {
                throw new IllegalStateException("Worker Java externo terminó con código " + process.exitValue()
                        + ": " + stderr.text());
            }
            if (!Files.isRegularFile(output)) {
                throw new IllegalStateException("El worker Java externo no produjo respuesta.");
            }
            return JavaToolchainJsonCodec.fromJson(Files.readString(output, StandardCharsets.UTF_8),
                    ParsedCodeProject.class);
        } catch (IOException | InterruptedException exception) {
            if (exception instanceof InterruptedException) {
                Thread.currentThread().interrupt();
            }
            throw new IllegalStateException("No se pudo ejecutar la toolchain Java externa: " + safeMessage(exception),
                    exception);
        } finally {
            deleteRecursively(tempDirectory);
        }
    }

    boolean workerUsable(JavaToolchain toolchain) {
        Process process = null;
        try {
            ProcessBuilder builder = new ProcessBuilder(workerProbeCommand(toolchain));
            sanitizeJavaEnvironment(builder.environment());
            process = builder.start();
            StreamCapture stdout = StreamCapture.start(process.getInputStream(), 64 * 1024);
            StreamCapture stderr = StreamCapture.start(process.getErrorStream(), 64 * 1024);
            boolean finished = process.waitFor(Math.min(policy.timeout().toMillis(), 10_000L), TimeUnit.MILLISECONDS);
            if (!finished) {
                destroyTree(process);
                return false;
            }
            stdout.await();
            stderr.await();
            return process.exitValue() == 0 && stdout.text().contains(JavaExternalToolchainWorker.PROBE_MARKER);
        } catch (IOException | InterruptedException exception) {
            if (exception instanceof InterruptedException) {
                Thread.currentThread().interrupt();
            }
            return false;
        } finally {
            if (process != null && process.isAlive()) {
                destroyTree(process);
            }
        }
    }

    private static List<String> workerCommand(JavaToolchain toolchain, Path input, Path output) {
        List<String> command = baseCommand(toolchain);
        command.add(JavaExternalToolchainWorker.class.getName());
        command.add(input.toString());
        command.add(output.toString());
        return command;
    }

    private static List<String> workerProbeCommand(JavaToolchain toolchain) {
        List<String> command = baseCommand(toolchain);
        command.add(JavaExternalToolchainWorker.class.getName());
        command.add("--probe");
        return command;
    }

    private static List<String> baseCommand(JavaToolchain toolchain) {
        ArrayList<String> command = new ArrayList<>();
        command.add(toolchain.javaExecutable().toString());
        command.add("--add-modules");
        command.add("jdk.compiler");
        command.add("-cp");
        command.add(System.getProperty("java.class.path", ""));
        return command;
    }

    private static void sanitizeJavaEnvironment(java.util.Map<String, String> environment) {
        environment.remove("JAVA_TOOL_OPTIONS");
        environment.remove("_JAVA_OPTIONS");
        environment.remove("JDK_JAVA_OPTIONS");
        environment.remove("CLASSPATH");
    }

    private static void destroyTree(Process process) {
        process.descendants().forEach(handle -> {
            try { handle.destroyForcibly(); } catch (RuntimeException ignored) {}
        });
        try { process.destroyForcibly(); } catch (RuntimeException ignored) {}
    }

    private static String safeMessage(Exception exception) {
        String message = exception.getMessage();
        return message == null || message.isBlank() ? exception.getClass().getSimpleName() : message;
    }

    private static void deleteRecursively(Path path) {
        if (path == null || !Files.exists(path)) return;
        try (var stream = Files.walk(path)) {
            stream.sorted(java.util.Comparator.reverseOrder()).forEach(item -> {
                try { Files.deleteIfExists(item); } catch (IOException ignored) {}
            });
        } catch (IOException ignored) {}
    }

    private static final class StreamCapture {
        private final Thread thread;
        private final ByteArrayOutputStream buffer;
        private final long limit;
        private volatile boolean exceeded;

        private StreamCapture(InputStream input, long limit) {
            this.buffer = new ByteArrayOutputStream();
            this.limit = limit;
            this.thread = Thread.ofVirtual().start(() -> read(input));
        }

        static StreamCapture start(InputStream input, long limit) {
            return new StreamCapture(input, limit);
        }

        private void read(InputStream input) {
            try (input) {
                byte[] chunk = new byte[8192];
                int read;
                long total = 0;
                while ((read = input.read(chunk)) >= 0) {
                    total += read;
                    if (total > limit) {
                        exceeded = true;
                        continue;
                    }
                    buffer.write(chunk, 0, read);
                }
            } catch (IOException ignored) {}
        }

        void await() throws InterruptedException {
            thread.join();
        }

        boolean exceeded() { return exceeded; }

        String text() { return buffer.toString(StandardCharsets.UTF_8); }
    }
}
