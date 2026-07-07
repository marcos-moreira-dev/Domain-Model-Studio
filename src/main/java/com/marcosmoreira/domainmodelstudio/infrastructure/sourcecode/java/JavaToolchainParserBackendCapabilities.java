package com.marcosmoreira.domainmodelstudio.infrastructure.sourcecode.java;

import com.marcosmoreira.domainmodelstudio.application.sourcecode.SourceLanguage;
import com.marcosmoreira.domainmodelstudio.application.sourcecode.SourceLanguageVersion;
import com.marcosmoreira.domainmodelstudio.application.sourcecode.capability.SourceCodeParserBackendDescriptor;
import com.marcosmoreira.domainmodelstudio.application.sourcecode.capability.SourceCodeParserCapability;
import com.marcosmoreira.domainmodelstudio.application.sourcecode.capability.SourceCodeParserCapabilityLevel;
import com.marcosmoreira.domainmodelstudio.application.sourcecode.capability.SourceCodeParserCapabilityRequest;
import com.marcosmoreira.domainmodelstudio.infrastructure.sourcecode.java.toolchain.DefaultJavaToolchainLocator;
import com.marcosmoreira.domainmodelstudio.infrastructure.sourcecode.java.toolchain.DefaultJavaToolchainRequirementResolver;
import com.marcosmoreira.domainmodelstudio.infrastructure.sourcecode.java.toolchain.JavaToolchain;
import com.marcosmoreira.domainmodelstudio.infrastructure.sourcecode.java.toolchain.JavaToolchainLocator;
import com.marcosmoreira.domainmodelstudio.infrastructure.sourcecode.java.toolchain.JavaToolchainMatch;
import com.marcosmoreira.domainmodelstudio.infrastructure.sourcecode.java.toolchain.JavaToolchainMatcher;
import com.marcosmoreira.domainmodelstudio.infrastructure.sourcecode.java.toolchain.JavaToolchainRequirement;
import com.marcosmoreira.domainmodelstudio.infrastructure.sourcecode.java.toolchain.JavaToolchainRequirementResolution;
import com.marcosmoreira.domainmodelstudio.infrastructure.sourcecode.java.toolchain.JavaToolchainRequirementResolver;
import java.io.DataInputStream;
import java.io.IOException;
import java.nio.charset.StandardCharsets;
import java.nio.file.Files;
import java.nio.file.Path;
import java.util.ArrayList;
import java.util.Comparator;
import java.util.List;
import java.util.Map;
import java.util.Optional;
import java.util.OptionalInt;
import java.util.concurrent.ConcurrentHashMap;
import java.util.concurrent.TimeUnit;
import javax.tools.JavaCompiler;
import javax.tools.ToolProvider;

/** Evalúa y selecciona el javac real más fiel entre los JDK disponibles. */
final class JavaToolchainParserBackendCapabilities {
    private static final int MIN_REVIEWED_RELEASE = 8;
    private final JavaToolchainLocator locator;
    private final JavaToolchainRequirementResolver requirementResolver;
    private final JavaToolchainMatcher matcher;
    private final JavaExternalToolchainParser externalParser;
    private final JavaCompiler currentCompiler;
    private final int currentRuntimeFeature;
    private final JavaParserCapabilityCertification certification = new JavaParserCapabilityCertification();
    private final JavaPreviewFeaturePolicyResolver previewResolver = new JavaPreviewFeaturePolicyResolver();
    private final Map<String, Boolean> releaseProbeCache = new ConcurrentHashMap<>();
    private final Map<String, Boolean> workerProbeCache = new ConcurrentHashMap<>();

    JavaToolchainParserBackendCapabilities() {
        this(new DefaultJavaToolchainLocator(), new DefaultJavaToolchainRequirementResolver(),
                new JavaToolchainMatcher(), new JavaExternalToolchainParser(),
                ToolProvider.getSystemJavaCompiler(), Runtime.version().feature());
    }

    JavaToolchainParserBackendCapabilities(JavaToolchainLocator locator,
                                           JavaExternalToolchainParser externalParser,
                                           JavaCompiler currentCompiler,
                                           int currentRuntimeFeature) {
        this(locator, new DefaultJavaToolchainRequirementResolver(), new JavaToolchainMatcher(),
                externalParser, currentCompiler, currentRuntimeFeature);
    }

    JavaToolchainParserBackendCapabilities(JavaToolchainLocator locator,
                                           JavaToolchainRequirementResolver requirementResolver,
                                           JavaToolchainMatcher matcher,
                                           JavaExternalToolchainParser externalParser,
                                           JavaCompiler currentCompiler,
                                           int currentRuntimeFeature) {
        this.locator = locator;
        this.requirementResolver = requirementResolver;
        this.matcher = matcher;
        this.externalParser = externalParser;
        this.currentCompiler = currentCompiler;
        this.currentRuntimeFeature = Math.max(MIN_REVIEWED_RELEASE, currentRuntimeFeature);
    }

    JavaToolchainSelection select(SourceCodeParserCapabilityRequest request) {
        SourceCodeParserCapabilityRequest normalized = request == null
                ? SourceCodeParserCapabilityRequest.withoutProjectContext(SourceLanguage.JAVA, null)
                : request;
        SourceLanguageVersion requested = normalized.version() == null
                ? SourceLanguageVersion.flexible(SourceLanguage.JAVA) : normalized.version();
        if (normalized.language() != SourceLanguage.JAVA || requested.language() != SourceLanguage.JAVA) {
            SourceCodeParserCapability unsupported = new SourceCodeParserCapability(defaultDescriptor(), requested,
                    SourceCodeParserCapabilityLevel.UNSUPPORTED, "", false,
                    List.of("Los backends javac solo interpretan Java."));
            return new JavaToolchainSelection(null, unsupported, false);
        }

        JavaToolchainRequirementResolution requirementResolution = requirementResolver.resolve(normalized.sourceRoot());
        JavaToolchainRequirement requirement = requirementResolution.requirementOptional().orElse(null);
        JavaPreviewFeaturePolicy previewPolicy = previewResolver.resolve(normalized.sourceRoot());

        List<JavaToolchain> toolchains = locator.discover(normalized.sourceRoot());
        if (toolchains.isEmpty()) {
            SourceCodeParserCapability unsupported = new SourceCodeParserCapability(defaultDescriptor(), requested,
                    SourceCodeParserCapabilityLevel.UNSUPPORTED, "", false,
                    resolutionFindings(requirementResolution,
                            List.of("No se descubrió ningún JDK completo con java y javac.")));
            return new JavaToolchainSelection(null, unsupported, false);
        }

        OptionalInt release = requested.versionHint().isBlank()
                ? OptionalInt.empty() : parseJavaFeature(requested.versionHint());
        if (!requested.versionHint().isBlank() && release.isEmpty()) {
            SourceCodeParserCapability unknown = new SourceCodeParserCapability(defaultDescriptor(), requested,
                    SourceCodeParserCapabilityLevel.UNKNOWN, "", false,
                    List.of("No se pudo normalizar la versión Java solicitada a una release numérica."));
            return new JavaToolchainSelection(null, unknown, false);
        }

        List<JavaToolchainSelection> evaluated = new ArrayList<>();
        for (JavaToolchain toolchain : toolchains) {
            JavaToolchainMatch match = matcher.match(toolchain, requirement);
            JavaToolchainSelection selection = requirement != null && !match.matches()
                    ? requirementMismatch(toolchain, requested, requirement, match)
                    : evaluate(toolchain, requested, release, previewPolicy);
            evaluated.add(withResolutionContext(selection, requirementResolution, match));
        }
        return evaluated.stream().max(JavaToolchainSelectionOrdering.comparator(requirement)).orElseGet(() -> {
            SourceCodeParserCapability unsupported = new SourceCodeParserCapability(defaultDescriptor(), requested,
                    SourceCodeParserCapabilityLevel.UNSUPPORTED, "", false,
                    resolutionFindings(requirementResolution,
                            List.of("Ninguna toolchain Java descubierta pudo evaluar la solicitud.")));
            return new JavaToolchainSelection(null, unsupported, false);
        });
    }

    private JavaToolchainSelection requirementMismatch(JavaToolchain toolchain,
                                                        SourceLanguageVersion requested,
                                                        JavaToolchainRequirement requirement,
                                                        JavaToolchainMatch match) {
        List<String> details = new ArrayList<>();
        details.add("La toolchain no satisface el requirement declarativo del proyecto: "
                + requirement.summary() + ".");
        return new JavaToolchainSelection(toolchain,
                new SourceCodeParserCapability(descriptor(toolchain), requested,
                        SourceCodeParserCapabilityLevel.UNSUPPORTED, "", false,
                        findings(toolchain, details)),
                !toolchain.currentRuntime());
    }

    private JavaToolchainSelection withResolutionContext(JavaToolchainSelection selection,
                                                         JavaToolchainRequirementResolution resolution,
                                                         JavaToolchainMatch match) {
        SourceCodeParserCapability capability = selection.capability();
        List<String> context = new ArrayList<>(capability.findings());
        resolution.requirementOptional().ifPresent(requirement -> {
            context.add("Requirement de proyecto aplicado: " + requirement.summary() + ".");
            context.addAll(requirement.evidence());
        });
        if (match != null && resolution.requirementOptional().isPresent()) {
            context.addAll(match.findings());
        }
        context.addAll(resolution.warnings());

        SourceCodeParserCapabilityLevel level = capability.level();
        if (resolution.requirementOptional().isEmpty() && !resolution.warnings().isEmpty()) {
            context.add("La selección declarativa del JDK quedó ambigua o ilegible; DMS no eligió un requirement al azar.");
            if (level == SourceCodeParserCapabilityLevel.FULL) {
                level = SourceCodeParserCapabilityLevel.PARTIAL;
            }
        }
        SourceCodeParserCapability contextual = new SourceCodeParserCapability(
                capability.backend(), capability.requestedVersion(), level,
                capability.effectiveVersion(), capability.syntaxVersionEnforced(), context);
        return new JavaToolchainSelection(selection.toolchain(), contextual, selection.externalWorker());
    }

    private static List<String> resolutionFindings(JavaToolchainRequirementResolution resolution,
                                                   List<String> primary) {
        List<String> findings = new ArrayList<>(primary);
        resolution.requirementOptional().ifPresent(requirement -> {
            findings.add("Requirement de proyecto: " + requirement.summary() + ".");
            findings.addAll(requirement.evidence());
        });
        findings.addAll(resolution.warnings());
        return List.copyOf(findings);
    }

    private JavaToolchainSelection evaluate(JavaToolchain toolchain,
                                            SourceLanguageVersion requested,
                                            OptionalInt release,
                                            JavaPreviewFeaturePolicy previewPolicy) {
        SourceCodeParserBackendDescriptor descriptor = descriptor(toolchain);
        if (release.isEmpty()) {
            if (toolchain.currentRuntime() && currentCompiler != null) {
                return new JavaToolchainSelection(toolchain,
                        certification.certify(toolchain, descriptor, requested, toolchain.featureVersion(), false,
                                previewPolicy, "Sin release explícita: se usa la gramática del JDK que ejecuta DMS."),
                        false);
            }
            if (externalWorkerUsable(toolchain)) {
                return new JavaToolchainSelection(toolchain,
                        certification.certify(toolchain, descriptor, requested, toolchain.featureVersion(), false,
                                previewPolicy, "Sin release explícita: se usa la gramática del JDK externo seleccionado."),
                        true);
            }
            return unsupported(toolchain, requested,
                    "La toolchain no puede ejecutar el worker AST externo de DMS.");
        }

        int feature = release.getAsInt();
        if (feature < MIN_REVIEWED_RELEASE) {
            return unsupported(toolchain, requested,
                    "DMS no certifica el importador Java para releases anteriores a " + MIN_REVIEWED_RELEASE + ".");
        }
        if (feature > toolchain.featureVersion()) {
            return unsupported(toolchain, requested,
                    "JDK " + toolchain.featureVersion() + " no puede imponer una release futura " + feature + ".");
        }
        if (previewPolicy.enabled() && feature != toolchain.featureVersion()) {
            return unsupported(toolchain, requested,
                    "Preview Java solo puede habilitarse para la release propia del JDK seleccionado; "
                            + "JDK " + toolchain.featureVersion() + " no puede reactivar preview de Java " + feature + ".");
        }
        if (!supportsRelease(toolchain, feature, previewPolicy.enabled())) {
            return unsupported(toolchain, requested,
                    "El javac de esta toolchain no acepta --release " + feature
                            + (previewPolicy.enabled() ? " con --enable-preview." : "."));
        }
        if (toolchain.currentRuntime() && currentCompiler != null) {
            return new JavaToolchainSelection(toolchain,
                    certification.certify(toolchain, descriptor, requested, feature, true, previewPolicy,
                            "La release se impone al JavacTask in-process mediante --release."
                                    + (previewPolicy.enabled() ? " Preview se habilita explícitamente." : "")),
                    false);
        }
        if (!externalWorkerUsable(toolchain)) {
            return unsupported(toolchain, requested,
                    "javac acepta la release, pero el worker AST externo no puede ejecutarse; "
                            + "esa toolchain no es un backend de parsing utilizable.");
        }
        return new JavaToolchainSelection(toolchain,
                certification.certify(toolchain, descriptor, requested, feature, true, previewPolicy,
                        "La release se impone en un JavacTask ejecutado por el JDK externo seleccionado."
                                + (previewPolicy.enabled() ? " Preview se habilita explícitamente." : "")),
                true);
    }

    private JavaToolchainSelection unsupported(JavaToolchain toolchain,
                                               SourceLanguageVersion requested,
                                               String reason) {
        return new JavaToolchainSelection(toolchain,
                new SourceCodeParserCapability(descriptor(toolchain), requested,
                        SourceCodeParserCapabilityLevel.UNSUPPORTED, "", false,
                        findings(toolchain, reason)),
                !toolchain.currentRuntime());
    }

    private boolean supportsRelease(JavaToolchain toolchain, int release, boolean previewEnabled) {
        String key = toolchain.id() + ":" + release + ":preview=" + previewEnabled;
        return releaseProbeCache.computeIfAbsent(key, ignored -> {
            if (toolchain.currentRuntime() && currentCompiler != null) {
                return probeCurrentRelease(release, previewEnabled);
            }
            return probeExternalRelease(toolchain, release, previewEnabled);
        });
    }

    private boolean probeCurrentRelease(int release, boolean previewEnabled) {
        Path temp = null;
        try {
            temp = Files.createTempDirectory("dms-javac-release-");
            Path source = Files.writeString(temp.resolve("DmsReleaseProbe.java"),
                    "final class DmsReleaseProbe {}\n", StandardCharsets.UTF_8);
            java.io.OutputStream sink = java.io.OutputStream.nullOutputStream();
            List<String> arguments = new ArrayList<>(List.of(
                    "-proc:none", "--release", Integer.toString(release)));
            if (previewEnabled) arguments.add("--enable-preview");
            arguments.addAll(List.of("-d", temp.toString(), source.toString()));
            int result = currentCompiler.run(null, sink, sink, arguments.toArray(String[]::new));
            return result == 0;
        } catch (IOException | RuntimeException exception) {
            return false;
        } finally {
            deleteRecursively(temp);
        }
    }

    private boolean probeExternalRelease(JavaToolchain toolchain, int release, boolean previewEnabled) {
        Path temp = null;
        Process process = null;
        try {
            temp = Files.createTempDirectory("dms-javac-ext-release-");
            Path source = Files.writeString(temp.resolve("DmsReleaseProbe.java"),
                    "final class DmsReleaseProbe {}\n", StandardCharsets.UTF_8);
            List<String> command = new ArrayList<>(List.of(toolchain.javacExecutable().toString(),
                    "-proc:none", "--release", Integer.toString(release)));
            if (previewEnabled) command.add("--enable-preview");
            command.addAll(List.of("-d", temp.toString(), source.toString()));
            ProcessBuilder builder = new ProcessBuilder(command).redirectErrorStream(true);
            sanitizeJavaEnvironment(builder.environment());
            process = builder.start();
            boolean finished = process.waitFor(10, TimeUnit.SECONDS);
            if (!finished) {
                process.destroyForcibly();
                return false;
            }
            process.getInputStream().readAllBytes();
            return process.exitValue() == 0;
        } catch (IOException | InterruptedException exception) {
            if (exception instanceof InterruptedException) Thread.currentThread().interrupt();
            return false;
        } finally {
            if (process != null && process.isAlive()) process.destroyForcibly();
            deleteRecursively(temp);
        }
    }

    private boolean externalWorkerUsable(JavaToolchain toolchain) {
        if (toolchain.currentRuntime()) {
            return currentCompiler != null;
        }
        if (toolchain.featureVersion() < requiredWorkerJavaFeature()) {
            return false;
        }
        return workerProbeCache.computeIfAbsent(toolchain.id(), ignored -> externalParser.workerUsable(toolchain));
    }

    List<String> javacOptions(SourceCodeParserCapability capability, boolean previewEnabled) {
        ArrayList<String> options = new ArrayList<>(List.of("-proc:none", "-Xlint:none"));
        if (capability != null && capability.syntaxVersionEnforced() && !capability.effectiveVersion().isBlank()) {
            options.add("--release");
            options.add(capability.effectiveVersion());
        }
        if (previewEnabled) {
            options.add("--enable-preview");
        }
        return List.copyOf(options);
    }

    boolean previewEnabled(com.marcosmoreira.domainmodelstudio.application.sourcecode.SourceRoot sourceRoot) {
        return previewResolver.resolve(sourceRoot).enabled();
    }

    private static SourceCodeParserBackendDescriptor descriptor(JavaToolchain toolchain) {
        return new SourceCodeParserBackendDescriptor(
                "java-javac-tree-api:" + toolchain.id(),
                "JDK javac Tree API - JDK " + toolchain.featureVersion(),
                Integer.toString(toolchain.featureVersion()),
                toolchain.runtimeVersion(),
                SourceLanguage.JAVA);
    }

    private SourceCodeParserBackendDescriptor defaultDescriptor() {
        return new SourceCodeParserBackendDescriptor("java-javac-toolchain-selector",
                "Java javac Toolchain Selector", Integer.toString(currentRuntimeFeature),
                System.getProperty("java.version", ""), SourceLanguage.JAVA);
    }

    private static List<String> findings(JavaToolchain toolchain, String primary) {
        return findings(toolchain, List.of(primary));
    }

    private static List<String> findings(JavaToolchain toolchain, List<String> primary) {
        List<String> findings = new ArrayList<>(primary);
        findings.add("Toolchain: " + toolchain.displayLabel() + ".");
        findings.addAll(toolchain.evidence());
        return List.copyOf(findings);
    }

    private static OptionalInt parseJavaFeature(String hint) {
        String normalized = hint == null ? "" : hint.strip();
        if (normalized.isBlank()) return OptionalInt.empty();
        if (normalized.startsWith("1.")) normalized = normalized.substring(2);
        int end = 0;
        while (end < normalized.length() && Character.isDigit(normalized.charAt(end))) end++;
        if (end == 0) return OptionalInt.empty();
        try {
            return OptionalInt.of(Integer.parseInt(normalized.substring(0, end)));
        } catch (NumberFormatException exception) {
            return OptionalInt.empty();
        }
    }

    private static int requiredWorkerJavaFeature() {
        String resource = "/" + JavaExternalToolchainWorker.class.getName().replace('.', '/') + ".class";
        try (var input = JavaExternalToolchainWorker.class.getResourceAsStream(resource)) {
            if (input == null) return Runtime.version().feature();
            try (DataInputStream data = new DataInputStream(input)) {
                if (data.readInt() != 0xCAFEBABE) return Runtime.version().feature();
                data.readUnsignedShort();
                int major = data.readUnsignedShort();
                return Math.max(1, major - 44);
            }
        } catch (IOException exception) {
            return Runtime.version().feature();
        }
    }

    private static void sanitizeJavaEnvironment(Map<String, String> environment) {
        environment.remove("JAVA_TOOL_OPTIONS");
        environment.remove("_JAVA_OPTIONS");
        environment.remove("JDK_JAVA_OPTIONS");
        environment.remove("CLASSPATH");
    }

    private static void deleteRecursively(Path path) {
        if (path == null || !Files.exists(path)) return;
        try (var stream = Files.walk(path)) {
            stream.sorted(Comparator.reverseOrder()).forEach(item -> {
                try { Files.deleteIfExists(item); } catch (IOException ignored) {}
            });
        } catch (IOException ignored) {}
    }

    record JavaToolchainSelection(JavaToolchain toolchain,
                                  SourceCodeParserCapability capability,
                                  boolean externalWorker) {}
}
