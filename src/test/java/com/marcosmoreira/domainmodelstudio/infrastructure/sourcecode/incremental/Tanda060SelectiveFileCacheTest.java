package com.marcosmoreira.domainmodelstudio.infrastructure.sourcecode.incremental;

import static org.junit.jupiter.api.Assertions.assertEquals;

import com.marcosmoreira.domainmodelstudio.application.sourcecode.ParsedCodeProject;
import com.marcosmoreira.domainmodelstudio.application.sourcecode.SourceCodeParseRequest;
import com.marcosmoreira.domainmodelstudio.application.sourcecode.SourceFileCandidate;
import com.marcosmoreira.domainmodelstudio.application.sourcecode.SourceLanguage;
import com.marcosmoreira.domainmodelstudio.application.sourcecode.SourceLanguageVersion;
import com.marcosmoreira.domainmodelstudio.application.sourcecode.SourceRoot;
import com.marcosmoreira.domainmodelstudio.application.sourcecode.SourceRootKind;
import com.marcosmoreira.domainmodelstudio.application.sourcecode.capability.SourceCodeParserBackendDescriptor;
import com.marcosmoreira.domainmodelstudio.application.sourcecode.capability.SourceCodeParserCapability;
import com.marcosmoreira.domainmodelstudio.application.sourcecode.capability.SourceCodeParserCapabilityLevel;
import java.nio.file.Files;
import java.nio.file.Path;
import java.util.List;
import java.util.concurrent.atomic.AtomicInteger;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.io.TempDir;

class Tanda060SelectiveFileCacheTest {

    @TempDir
    Path tempDir;

    @Test
    void reparsesOnlyChangedFileAndPrunesDeletedFileEntry() throws Exception {
        Path a = Files.writeString(tempDir.resolve("A.ts"), "export class A {}");
        Path b = Files.writeString(tempDir.resolve("B.ts"), "export class B {}");
        SourceRoot root = root();
        SourceCodeParserCapability capability = capability();
        InMemorySourceCodeIncrementalParseCache cache = new InMemorySourceCodeIncrementalParseCache(32);
        AtomicInteger loads = new AtomicInteger();

        var first = cache.getOrComputeFiles(request(root, a, b), capability,
                request -> parsed(loads.incrementAndGet()));
        assertEquals(0, first.reusedFiles());
        assertEquals(2, first.reparsedFiles());

        var second = cache.getOrComputeFiles(request(root, a, b), capability,
                request -> parsed(loads.incrementAndGet()));
        assertEquals(2, second.reusedFiles());
        assertEquals(0, second.reparsedFiles());

        Files.writeString(b, "export class B { value = 2; }");
        var third = cache.getOrComputeFiles(request(root, a, b), capability,
                request -> parsed(loads.incrementAndGet()));
        assertEquals(1, third.reusedFiles());
        assertEquals(1, third.reparsedFiles());
        assertEquals(3, loads.get());

        Files.delete(a);
        var fourth = cache.getOrComputeFiles(request(root, b), capability,
                request -> parsed(loads.incrementAndGet()));
        assertEquals(1, fourth.reusedFiles());
        assertEquals(0, fourth.reparsedFiles());
        assertEquals(1, cache.stats().entries());
    }

    private SourceCodeParseRequest request(SourceRoot root, Path... paths) {
        List<SourceFileCandidate> files = java.util.Arrays.stream(paths)
                .map(path -> new SourceFileCandidate(path, tempDir.relativize(path), SourceLanguage.TYPESCRIPT, root.id()))
                .toList();
        return new SourceCodeParseRequest(root, version(), files, null, null, capability());
    }

    private SourceRoot root() {
        return new SourceRoot("root", "root", tempDir, SourceRootKind.SHARED, List.of(version()));
    }

    private SourceLanguageVersion version() {
        return SourceLanguageVersion.flexible(SourceLanguage.TYPESCRIPT);
    }

    private SourceCodeParserCapability capability() {
        return new SourceCodeParserCapability(
                new SourceCodeParserBackendDescriptor("test-ts", "test", "1", "21", SourceLanguage.TYPESCRIPT),
                version(), SourceCodeParserCapabilityLevel.FULL, "5", true, List.of());
    }

    private ParsedCodeProject parsed(int run) {
        return new ParsedCodeProject("run-" + run, List.of(), List.of(), List.of(), List.of(), List.of());
    }
}
