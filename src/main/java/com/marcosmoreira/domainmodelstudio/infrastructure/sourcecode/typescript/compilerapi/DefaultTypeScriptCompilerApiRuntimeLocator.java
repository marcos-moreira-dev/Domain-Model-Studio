package com.marcosmoreira.domainmodelstudio.infrastructure.sourcecode.typescript.compilerapi;

import java.io.IOException;
import java.nio.charset.StandardCharsets;
import java.nio.file.Files;
import java.nio.file.Path;
import java.util.LinkedHashMap;
import java.util.Map;
import java.util.Optional;
import java.util.concurrent.ExecutionException;
import java.util.concurrent.ExecutorService;
import java.util.concurrent.Executors;
import java.util.concurrent.Future;
import java.util.concurrent.TimeUnit;
import java.util.concurrent.TimeoutException;

/**
 * Descubrimiento conservador y auditable: configuración administrada, override explícito,
 * compiler global y proyecto local solo con opt-in. Nunca descarga dependencias.
 */
public final class DefaultTypeScriptCompilerApiRuntimeLocator implements TypeScriptCompilerApiRuntimeLocator {
    private final TypeScriptCompilerApiRuntimePolicy policy;
    private final Map<String, Optional<TypeScriptCompilerApiRuntime>> cache = new LinkedHashMap<>();

    public DefaultTypeScriptCompilerApiRuntimeLocator() {
        this(TypeScriptCompilerApiRuntimePolicy.fromSystem());
    }

    public DefaultTypeScriptCompilerApiRuntimeLocator(TypeScriptCompilerApiRuntimePolicy policy) {
        this.policy = policy == null ? TypeScriptCompilerApiRuntimePolicy.defaults() : policy;
    }

    @Override
    public synchronized Optional<TypeScriptCompilerApiRuntime> locate(Path sourceRootPath) {
        Path root = sourceRootPath == null
                ? Path.of(System.getProperty("user.dir", ".")).toAbsolutePath().normalize()
                : sourceRootPath.toAbsolutePath().normalize();
        String key = root.toString();
        return cache.computeIfAbsent(key, ignored -> discover(root));
    }

    private Optional<TypeScriptCompilerApiRuntime> discover(Path root) {
        String defaultNode = firstNonBlank(
                System.getProperty("dms.node.executable"),
                System.getenv("DMS_NODE_EXECUTABLE"),
                "node"
        );

        String managedModule = firstNonBlank(
                System.getProperty("dms.typescript.managed.module"),
                System.getenv("DMS_TYPESCRIPT_MANAGED_MODULE")
        );
        if (!managedModule.isBlank()) {
            String managedNode = firstNonBlank(
                    System.getProperty("dms.typescript.managed.nodeExecutable"),
                    System.getenv("DMS_TYPESCRIPT_MANAGED_NODE_EXECUTABLE"),
                    defaultNode
            );
            Optional<TypeScriptCompilerApiRuntime> managed = runtimeFromModule(
                    managedNode, root, Path.of(managedModule),
                    TypeScriptCompilerApiRuntimeOrigin.MANAGED_CONFIGURATION,
                    TypeScriptCompilerApiRuntimeTrust.MANAGED
            );
            if (managed.isPresent()) return managed;
        }

        Optional<String> nodeVersion = runSingleLine(defaultNode, "--version");
        if (nodeVersion.isEmpty()) return Optional.empty();

        String explicitModule = firstNonBlank(
                System.getProperty("dms.typescript.module"),
                System.getenv("DMS_TYPESCRIPT_MODULE")
        );
        if (!explicitModule.isBlank()) {
            return inspectCompiler(defaultNode, root, Path.of(explicitModule))
                    .map(value -> runtime(defaultNode, nodeVersion.orElse(""), value,
                            TypeScriptCompilerApiRuntimeOrigin.EXPLICIT_OVERRIDE,
                            TypeScriptCompilerApiRuntimeTrust.USER_CONFIGURED));
        }

        Optional<CompilerProbe> compiler = resolveGlobalCompiler(defaultNode, root);
        if (compiler.isPresent()) {
            return compiler.map(value -> runtime(defaultNode, nodeVersion.orElse(""), value,
                    TypeScriptCompilerApiRuntimeOrigin.GLOBAL_INSTALLATION,
                    TypeScriptCompilerApiRuntimeTrust.SYSTEM_DISCOVERED));
        }
        if (policy.allowProjectLocalCompiler()) {
            compiler = resolveProjectCompiler(defaultNode, root);
            if (compiler.isPresent()) {
                return compiler.map(value -> runtime(defaultNode, nodeVersion.orElse(""), value,
                        TypeScriptCompilerApiRuntimeOrigin.PROJECT_LOCAL,
                        TypeScriptCompilerApiRuntimeTrust.PROJECT_APPROVED));
            }
        }
        return Optional.empty();
    }

    private Optional<TypeScriptCompilerApiRuntime> runtimeFromModule(
            String node,
            Path root,
            Path module,
            TypeScriptCompilerApiRuntimeOrigin origin,
            TypeScriptCompilerApiRuntimeTrust trust
    ) {
        Optional<String> nodeVersion = runSingleLine(node, "--version");
        if (nodeVersion.isEmpty()) return Optional.empty();
        return inspectCompiler(node, root, module)
                .map(value -> runtime(node, nodeVersion.orElse(""), value, origin, trust));
    }

    private static TypeScriptCompilerApiRuntime runtime(
            String node,
            String nodeVersion,
            CompilerProbe compiler,
            TypeScriptCompilerApiRuntimeOrigin origin,
            TypeScriptCompilerApiRuntimeTrust trust
    ) {
        return new TypeScriptCompilerApiRuntime(
                node, nodeVersion, compiler.modulePath(), compiler.version(), origin, trust);
    }

    private Optional<CompilerProbe> resolveGlobalCompiler(String node, Path root) {
        String npm = firstNonBlank(
                System.getProperty("dms.npm.executable"),
                System.getenv("DMS_NPM_EXECUTABLE"),
                "npm"
        );
        Optional<String> globalRoot = run(npm, root, "root", "-g")
                .map(String::strip)
                .filter(value -> !value.isBlank());
        if (globalRoot.isEmpty()) return Optional.empty();
        try {
            Path module = Path.of(globalRoot.orElseThrow())
                    .resolve("typescript")
                    .resolve("lib")
                    .resolve("typescript.js")
                    .toAbsolutePath()
                    .normalize();
            return inspectCompiler(node, root, module);
        } catch (RuntimeException exception) {
            return Optional.empty();
        }
    }

    private Optional<CompilerProbe> resolveProjectCompiler(String node, Path root) {
        String script = "const p=require.resolve('typescript',{paths:[process.argv[1]]});"
                + "const ts=require(p);process.stdout.write(p+'\\t'+String(ts.version||''));";
        return run(node, root, "-e", script, root.toString()).flatMap(this::parseCompilerProbe);
    }

    private Optional<CompilerProbe> inspectCompiler(String node, Path root, Path modulePath) {
        Path normalized = modulePath.toAbsolutePath().normalize();
        if (!Files.isRegularFile(normalized)) return Optional.empty();
        String script = "const p=process.argv[1];const ts=require(p);"
                + "process.stdout.write(p+'\\t'+String(ts.version||''));";
        return run(node, root, "-e", script, normalized.toString()).flatMap(this::parseCompilerProbe);
    }

    private Optional<CompilerProbe> parseCompilerProbe(String output) {
        String normalized = output == null ? "" : output.strip();
        int tab = normalized.lastIndexOf('\t');
        if (tab <= 0 || tab >= normalized.length() - 1) return Optional.empty();
        try {
            Path path = Path.of(normalized.substring(0, tab)).toAbsolutePath().normalize();
            String version = normalized.substring(tab + 1).strip();
            return Files.isRegularFile(path) && !version.isBlank()
                    ? Optional.of(new CompilerProbe(path, version))
                    : Optional.empty();
        } catch (RuntimeException exception) {
            return Optional.empty();
        }
    }

    private Optional<String> runSingleLine(String executable, String... arguments) {
        return run(executable, Path.of(System.getProperty("user.dir", ".")), arguments)
                .map(String::strip)
                .filter(value -> !value.isBlank());
    }

    private Optional<String> run(String executable, Path workingDirectory, String... arguments) {
        Process process = null;
        ExecutorService reader = Executors.newSingleThreadExecutor();
        try {
            String[] command = new String[arguments.length + 1];
            command[0] = executable;
            System.arraycopy(arguments, 0, command, 1, arguments.length);
            ProcessBuilder builder = new ProcessBuilder(command);
            if (workingDirectory != null && Files.isDirectory(workingDirectory)) {
                builder.directory(workingDirectory.toFile());
            }
            if (policy.sanitizeEnvironment()) {
                TypeScriptExternalProcessSupport.sanitizeEnvironment(builder.environment());
            }
            builder.redirectErrorStream(true);
            process = builder.start();
            Process running = process;
            Future<byte[]> output = reader.submit(() -> TypeScriptExternalProcessSupport.readBounded(
                    running.getInputStream(), policy.maxProbeOutputBytes(),
                    TypeScriptCompilerApiFailureReason.STDOUT_LIMIT,
                    () -> TypeScriptExternalProcessSupport.terminate(running, policy.terminateDescendants())));
            boolean completed = running.waitFor(policy.probeTimeout().toMillis(), TimeUnit.MILLISECONDS);
            if (!completed) {
                TypeScriptExternalProcessSupport.terminate(running, policy.terminateDescendants());
                return Optional.empty();
            }
            byte[] bytes = output.get(2, TimeUnit.SECONDS);
            return running.exitValue() == 0
                    ? Optional.of(new String(bytes, StandardCharsets.UTF_8))
                    : Optional.empty();
        } catch (IOException | InterruptedException | ExecutionException | TimeoutException | RuntimeException exception) {
            if (exception instanceof InterruptedException) Thread.currentThread().interrupt();
            return Optional.empty();
        } finally {
            if (process != null && process.isAlive()) {
                TypeScriptExternalProcessSupport.terminate(process, policy.terminateDescendants());
            }
            reader.shutdownNow();
        }
    }

    private static String firstNonBlank(String... values) {
        for (String value : values == null ? new String[0] : values) {
            if (value != null && !value.isBlank()) return value.strip();
        }
        return "";
    }

    private record CompilerProbe(Path modulePath, String version) {
    }
}
