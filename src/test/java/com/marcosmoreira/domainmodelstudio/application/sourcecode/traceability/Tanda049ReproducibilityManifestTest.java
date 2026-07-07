package com.marcosmoreira.domainmodelstudio.application.sourcecode.traceability;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertFalse;
import static org.junit.jupiter.api.Assertions.assertNotEquals;
import static org.junit.jupiter.api.Assertions.assertTrue;

import com.marcosmoreira.domainmodelstudio.application.sourcecode.*;
import com.marcosmoreira.domainmodelstudio.application.sourcecode.capability.SourceCodeParserCapabilityLevel;
import com.marcosmoreira.domainmodelstudio.application.sourcecode.compatibility.CompatibilityProfileMode;
import com.marcosmoreira.domainmodelstudio.infrastructure.sourcecode.traceability.Sha256SourceCodeReproducibilityManifestFactory;
import java.nio.file.Files;
import java.nio.file.Path;
import java.util.List;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.io.TempDir;

class Tanda049ReproducibilityManifestTest {

    @TempDir Path tempDir;

    @Test
    void sameRepositoryContentInDifferentCheckoutPathsShouldProduceSameRunFingerprint() throws Exception {
        Path first = tempDir.resolve("checkout-a");
        Path second = tempDir.resolve("checkout-b");
        Files.createDirectories(first.resolve("src"));
        Files.createDirectories(second.resolve("src"));
        Files.writeString(first.resolve("src/A.java"), "class A { int x; }\n");
        Files.writeString(second.resolve("src/A.java"), "class A { int x; }\n");

        var factory = new Sha256SourceCodeReproducibilityManifestFactory();
        SourceCodeReproducibilityManifest a = factory.create(scan(first), List.of(), List.of(), project());
        SourceCodeReproducibilityManifest b = factory.create(scan(second), List.of(), List.of(), project());

        assertTrue(a.available());
        assertEquals(a.inputFingerprint(), b.inputFingerprint());
        assertEquals(a.outputFingerprint(), b.outputFingerprint());
        assertEquals(a.runFingerprint(), b.runFingerprint());
        String report = new SourceCodeTraceabilityReportFormatter().format(a);
        assertFalse(report.contains(tempDir.toString()));
    }

    @Test
    void fileOrderingShouldNotChangeFingerprintButContentChangeShould() throws Exception {
        Path root = tempDir.resolve("repo");
        Files.createDirectories(root.resolve("src"));
        Files.writeString(root.resolve("src/A.java"), "class A {}\n");
        Files.writeString(root.resolve("src/B.java"), "class B {}\n");

        SourceFileCandidate a = file(root, "src/A.java");
        SourceFileCandidate b = file(root, "src/B.java");
        SourceRoot sourceRoot = sourceRoot(root);
        var factory = new Sha256SourceCodeReproducibilityManifestFactory();
        SourceCodeScanBuilder scans = new SourceCodeScanBuilder(sourceRoot, a, b);

        var first = factory.create(scans.forward(), List.of(), List.of(), project());
        var reversed = factory.create(scans.reversed(), List.of(), List.of(), project());
        assertEquals(first.runFingerprint(), reversed.runFingerprint());

        Files.writeString(root.resolve("src/B.java"), "class B { long changed; }\n");
        var changed = factory.create(scans.forward(), List.of(), List.of(), project());
        assertNotEquals(first.inputFingerprint(), changed.inputFingerprint());
        assertNotEquals(first.runFingerprint(), changed.runFingerprint());
    }


    @Test
    void backendDecisionChangeShouldAlterExecutionAndRunFingerprints() throws Exception {
        Path root = tempDir.resolve("decision-repo");
        Files.createDirectories(root.resolve("src"));
        Files.writeString(root.resolve("src/A.java"), "class A {}\n");
        var factory = new Sha256SourceCodeReproducibilityManifestFactory();

        SourceCodeParserExecutionTrace ast = trace("jdk-javac-ast", "21");
        SourceCodeParserExecutionTrace fallback = trace("java-lexical-fallback", "legacy");
        var first = factory.create(scan(root), List.of(), List.of(ast), project());
        var second = factory.create(scan(root), List.of(), List.of(fallback), project());

        assertEquals(first.inputFingerprint(), second.inputFingerprint());
        assertEquals(first.outputFingerprint(), second.outputFingerprint());
        assertNotEquals(first.executionFingerprint(), second.executionFingerprint());
        assertNotEquals(first.runFingerprint(), second.runFingerprint());
    }

    private SourceCodeParserExecutionTrace trace(String backendId, String backendVersion) {
        return new SourceCodeParserExecutionTrace(
                "java-main", "Java main", "", CompatibilityProfileMode.AUTO, SourceLanguage.JAVA,
                "21", "21", SourceCodeParserExecutionStatus.EXECUTED, backendId, backendId,
                SourceCodeParserCapabilityLevel.FULL, backendVersion, true, List.of(), List.of());
    }

    private SourceScanResult scan(Path root) {
        return new SourceScanResult(List.of(sourceRoot(root)), List.of(file(root, "src/A.java")), List.of(), List.of());
    }

    private SourceRoot sourceRoot(Path root) {
        return new SourceRoot("java-main", "Java main", root.resolve("src"), SourceRootKind.BACKEND,
                List.of(new SourceLanguageVersion(SourceLanguage.JAVA, "21", true)));
    }

    private SourceFileCandidate file(Path root, String relative) {
        return new SourceFileCandidate(root.resolve(relative), Path.of(relative), SourceLanguage.JAVA, "java-main");
    }

    private ParsedCodeProject project() {
        return new ParsedCodeProject("demo", List.of(), List.of(), List.of(), List.of(), List.of());
    }

    private record SourceCodeScanBuilder(SourceRoot root, SourceFileCandidate first, SourceFileCandidate second) {
        SourceScanResult forward() { return new SourceScanResult(List.of(root), List.of(first, second), List.of(), List.of()); }
        SourceScanResult reversed() { return new SourceScanResult(List.of(root), List.of(second, first), List.of(), List.of()); }
    }
}
