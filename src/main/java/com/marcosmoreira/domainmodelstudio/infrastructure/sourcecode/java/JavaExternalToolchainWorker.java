package com.marcosmoreira.domainmodelstudio.infrastructure.sourcecode.java;

import com.marcosmoreira.domainmodelstudio.application.sourcecode.ParsedCodeProject;
import com.marcosmoreira.domainmodelstudio.application.sourcecode.SourceFileCandidate;
import com.marcosmoreira.domainmodelstudio.application.sourcecode.SourceLanguage;
import com.marcosmoreira.domainmodelstudio.application.sourcecode.SourceLanguageVersion;
import com.marcosmoreira.domainmodelstudio.application.sourcecode.SourceRoot;
import com.marcosmoreira.domainmodelstudio.application.sourcecode.SourceRootKind;
import java.nio.charset.StandardCharsets;
import java.nio.file.Files;
import java.nio.file.Path;
import java.util.ArrayList;
import java.util.List;
import javax.tools.JavaCompiler;
import javax.tools.ToolProvider;

/** Proceso worker ejecutado por un JDK externo para usar su propio javac/Tree API. */
public final class JavaExternalToolchainWorker {
    static final String PROBE_MARKER = "DMS_JAVA_TOOLCHAIN_WORKER_OK";

    private JavaExternalToolchainWorker() {}

    public static void main(String[] args) throws Exception {
        if (args.length == 1 && "--probe".equals(args[0])) {
            JavaCompiler compiler = ToolProvider.getSystemJavaCompiler();
            if (compiler == null) {
                System.err.println("No JavaCompiler");
                System.exit(3);
            }
            System.out.print(PROBE_MARKER);
            return;
        }
        if (args.length != 2) {
            System.err.println("Uso: <request.json> <response.json>");
            System.exit(2);
        }
        Path requestPath = Path.of(args[0]);
        Path responsePath = Path.of(args[1]);
        WorkerRequest request = JavaToolchainJsonCodec.fromJson(
                Files.readString(requestPath, StandardCharsets.UTF_8), WorkerRequest.class);
        JavaCompiler compiler = ToolProvider.getSystemJavaCompiler();
        if (compiler == null) {
            throw new IllegalStateException("El JDK externo no expone JavaCompiler.");
        }
        SourceLanguageVersion version = new SourceLanguageVersion(SourceLanguage.JAVA,
                request.versionHint(), request.strict());
        List<SourceLanguageVersion> languageVersions = request.languageVersions().isEmpty()
                ? List.of(version) : request.languageVersions();
        SourceRoot root = new SourceRoot(request.rootId(), request.displayName(), Path.of(request.rootPath()),
                request.kind(), languageVersions);
        List<SourceFileCandidate> files = new ArrayList<>();
        for (WorkerFile file : request.files()) {
            files.add(new SourceFileCandidate(Path.of(file.absolutePath()), Path.of(file.relativePath()),
                    SourceLanguage.JAVA, root.id()));
        }
        List<String> options = new ArrayList<>(List.of("-proc:none", "-Xlint:none"));
        if (!request.effectiveRelease().isBlank()) {
            options.add("--release");
            options.add(request.effectiveRelease());
        }
        if (request.previewEnabled()) {
            options.add("--enable-preview");
        }
        ParsedCodeProject result = JavaJavacBatchParser.parse(root, files, compiler, options, null);
        Files.writeString(responsePath, JavaToolchainJsonCodec.toJson(result), StandardCharsets.UTF_8);
    }

    record WorkerRequest(String rootId,
                         String displayName,
                         String rootPath,
                         SourceRootKind kind,
                         String versionHint,
                         boolean strict,
                         String effectiveRelease,
                         boolean previewEnabled,
                         List<SourceLanguageVersion> languageVersions,
                         List<WorkerFile> files) {
        WorkerRequest {
            languageVersions = List.copyOf(languageVersions == null ? List.of() : languageVersions);
            files = List.copyOf(files == null ? List.of() : files);
            versionHint = versionHint == null ? "" : versionHint;
            effectiveRelease = effectiveRelease == null ? "" : effectiveRelease;
        }
    }

    record WorkerFile(String absolutePath, String relativePath) {}
}
