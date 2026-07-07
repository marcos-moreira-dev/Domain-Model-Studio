package com.marcosmoreira.domainmodelstudio.infrastructure.sourcecode.typescript.compilerapi;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertThrows;

import com.marcosmoreira.domainmodelstudio.application.sourcecode.SourceCodeParseRequest;
import com.marcosmoreira.domainmodelstudio.application.sourcecode.SourceFileCandidate;
import com.marcosmoreira.domainmodelstudio.application.sourcecode.SourceLanguage;
import com.marcosmoreira.domainmodelstudio.application.sourcecode.SourceLanguageVersion;
import com.marcosmoreira.domainmodelstudio.application.sourcecode.SourceRoot;
import com.marcosmoreira.domainmodelstudio.application.sourcecode.SourceRootKind;
import java.nio.file.Files;
import java.nio.file.Path;
import java.time.Duration;
import java.util.ArrayList;
import java.util.List;
import org.junit.jupiter.api.Assumptions;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.io.TempDir;

class TypeScriptCompilerApiAnalyzerLimitsTest {
    @TempDir
    Path tempDir;

    @Test
    void fileLimitShouldRejectBeforeStartingExternalProcess() throws Exception {
        SourceRoot root = root();
        List<SourceFileCandidate> files = new ArrayList<>();
        for (int index = 0; index < 3; index++) {
            Path file = Files.writeString(tempDir.resolve("f" + index + ".ts"), "export class F" + index + " {}\n");
            files.add(new SourceFileCandidate(file, Path.of(file.getFileName().toString()), SourceLanguage.TYPESCRIPT, root.id()));
        }
        TypeScriptCompilerApiAnalyzer analyzer = new TypeScriptCompilerApiAnalyzer(policy(Duration.ofSeconds(1), 2, 4096, 4096));
        TypeScriptCompilerApiRuntime runtime = new TypeScriptCompilerApiRuntime(
                "definitely-missing-node", "v0", tempDir.resolve("missing.js"), "5.8.3");

        var failure = assertThrows(TypeScriptCompilerApiExecutionException.class,
                () -> analyzer.analyze(runtime, new SourceCodeParseRequest(root, version(), files)));

        assertEquals(TypeScriptCompilerApiFailureReason.FILE_LIMIT, failure.reason());
    }


    @Test
    void requestLimitShouldRejectOversizedJsonBeforeStartingExternalProcess() throws Exception {
        SourceRoot root = root();
        List<SourceFileCandidate> files = new ArrayList<>();
        for (int index = 0; index < 30; index++) {
            String name = "very-long-typescript-source-file-name-" + index + "-for-request-limit.ts";
            Path file = Files.writeString(tempDir.resolve(name), "export class R" + index + " {}\n");
            files.add(new SourceFileCandidate(file, Path.of(name), SourceLanguage.TYPESCRIPT, root.id()));
        }
        TypeScriptCompilerApiExecutionPolicy requestPolicy = new TypeScriptCompilerApiExecutionPolicy(
                Duration.ofSeconds(1), 128, 100, 1024,
                1024 * 1024, 1024 * 1024, true, true);
        TypeScriptCompilerApiAnalyzer analyzer = new TypeScriptCompilerApiAnalyzer(requestPolicy);
        TypeScriptCompilerApiRuntime runtime = new TypeScriptCompilerApiRuntime(
                "definitely-missing-node", "v0", tempDir.resolve("missing.js"), "5.8.3");

        var failure = assertThrows(TypeScriptCompilerApiExecutionException.class,
                () -> analyzer.analyze(runtime, new SourceCodeParseRequest(root, version(), files)));

        assertEquals(TypeScriptCompilerApiFailureReason.REQUEST_LIMIT, failure.reason());
    }

    @Test
    void timeoutShouldKillHangingCompilerModule() throws Exception {
        Assumptions.assumeTrue(nodeAvailable(), "Este test requiere Node.js.");
        Path compiler = Files.writeString(tempDir.resolve("typescript-hang.cjs"), """
                const until=Date.now()+5000;
                while(Date.now()<until){}
                module.exports={version:'5.8.3'};
                """);
        Path file = Files.writeString(tempDir.resolve("sample.ts"), "export class Sample {}\n");
        SourceRoot root = root();
        TypeScriptCompilerApiAnalyzer analyzer = new TypeScriptCompilerApiAnalyzer(
                policy(Duration.ofMillis(200), 20, 1024 * 1024, 1024 * 1024));
        TypeScriptCompilerApiRuntime runtime = new TypeScriptCompilerApiRuntime(
                "node", "test", compiler, "5.8.3");

        var failure = assertThrows(TypeScriptCompilerApiExecutionException.class,
                () -> analyzer.analyze(runtime, new SourceCodeParseRequest(root, version(), List.of(
                        new SourceFileCandidate(file, Path.of("sample.ts"), SourceLanguage.TYPESCRIPT, root.id())))));

        assertEquals(TypeScriptCompilerApiFailureReason.TIMEOUT, failure.reason());
    }

    @Test
    void stdoutLimitShouldAbortNoisyExternalRuntime() throws Exception {
        Assumptions.assumeTrue(nodeAvailable(), "Este test requiere Node.js.");
        Path compiler = Files.writeString(tempDir.resolve("typescript-noisy.cjs"), """
                process.stdout.write('x'.repeat(10000));
                const until=Date.now()+3000;
                while(Date.now()<until){}
                module.exports={version:'5.8.3'};
                """);
        Path file = Files.writeString(tempDir.resolve("sample.ts"), "export class Sample {}\n");
        SourceRoot root = root();
        TypeScriptCompilerApiAnalyzer analyzer = new TypeScriptCompilerApiAnalyzer(
                policy(Duration.ofSeconds(3), 20, 2048, 1024 * 1024));
        TypeScriptCompilerApiRuntime runtime = new TypeScriptCompilerApiRuntime("node", "test", compiler, "5.8.3");

        var failure = assertThrows(TypeScriptCompilerApiExecutionException.class,
                () -> analyzer.analyze(runtime, new SourceCodeParseRequest(root, version(), List.of(
                        new SourceFileCandidate(file, Path.of("sample.ts"), SourceLanguage.TYPESCRIPT, root.id())))));

        assertEquals(TypeScriptCompilerApiFailureReason.STDOUT_LIMIT, failure.reason());
    }

    private TypeScriptCompilerApiExecutionPolicy policy(
            Duration timeout,
            int maxFiles,
            long maxStdout,
            long maxStderr
    ) {
        return new TypeScriptCompilerApiExecutionPolicy(
                timeout, 128, maxFiles, 1024 * 1024, maxStdout, maxStderr, true, true);
    }

    private SourceRoot root() {
        return new SourceRoot("frontend", "Frontend", tempDir, SourceRootKind.FRONTEND, List.of(version()));
    }

    private static SourceLanguageVersion version() {
        return SourceLanguageVersion.hinted(SourceLanguage.TYPESCRIPT, "5.8.3");
    }

    private static boolean nodeAvailable() {
        try {
            Process process = new ProcessBuilder("node", "--version").start();
            return process.waitFor() == 0;
        } catch (Exception exception) {
            return false;
        }
    }
}
