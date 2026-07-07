package com.marcosmoreira.domainmodelstudio.application.sourcecode.incremental;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertTrue;

import com.marcosmoreira.domainmodelstudio.application.sourcecode.ParsedCodeMetadataKeys;
import com.marcosmoreira.domainmodelstudio.application.sourcecode.ParsedCodeModule;
import com.marcosmoreira.domainmodelstudio.application.sourcecode.ParsedCodeProject;
import com.marcosmoreira.domainmodelstudio.application.sourcecode.ParsedCodeProjectNormalizer;
import com.marcosmoreira.domainmodelstudio.application.sourcecode.ParsedCodeSourceRoot;
import com.marcosmoreira.domainmodelstudio.application.sourcecode.ParsedCodeType;
import com.marcosmoreira.domainmodelstudio.application.sourcecode.ParsedCodeTypeKind;
import com.marcosmoreira.domainmodelstudio.application.sourcecode.SourceCodeImportRequest;
import com.marcosmoreira.domainmodelstudio.application.sourcecode.SourceCodeParseRequest;
import com.marcosmoreira.domainmodelstudio.application.sourcecode.SourceCodeParserPort;
import com.marcosmoreira.domainmodelstudio.application.sourcecode.SourceCodeParserRegistry;
import com.marcosmoreira.domainmodelstudio.application.sourcecode.SourceCodeProjectParserUseCase;
import com.marcosmoreira.domainmodelstudio.application.sourcecode.SourceFileCandidate;
import com.marcosmoreira.domainmodelstudio.application.sourcecode.SourceLanguage;
import com.marcosmoreira.domainmodelstudio.application.sourcecode.SourceLanguageVersion;
import com.marcosmoreira.domainmodelstudio.application.sourcecode.SourceRoot;
import com.marcosmoreira.domainmodelstudio.application.sourcecode.SourceRootKind;
import com.marcosmoreira.domainmodelstudio.application.sourcecode.SourceScanResult;
import com.marcosmoreira.domainmodelstudio.infrastructure.sourcecode.incremental.InMemorySourceCodeIncrementalParseCache;
import java.nio.file.Files;
import java.nio.file.Path;
import java.util.EnumMap;
import java.util.List;
import java.util.Map;
import java.util.concurrent.atomic.AtomicInteger;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.io.TempDir;

class Tanda047MultiLanguageIncrementalCacheTest {

    @TempDir
    Path temp;

    @Test
    void shouldReuseUnchangedLanguagesAndInvalidateOnlyChangedPartition() throws Exception {
        Path javaFile = write("src/App.java", "class App { }\n");
        Path tsFile = write("web/app.ts", "export class AppService {}\n");
        Path pyFile = write("py/app.py", "class AppModel:\n    pass\n");
        SourceRoot root = new SourceRoot("workspace", "workspace", temp, SourceRootKind.UNKNOWN,
                List.of(SourceLanguageVersion.flexible(SourceLanguage.JAVA),
                        SourceLanguageVersion.flexible(SourceLanguage.TYPESCRIPT),
                        SourceLanguageVersion.flexible(SourceLanguage.PYTHON)));
        SourceScanResult scan = new SourceScanResult(List.of(root), List.of(
                candidate(javaFile, SourceLanguage.JAVA, root),
                candidate(tsFile, SourceLanguage.TYPESCRIPT, root),
                candidate(pyFile, SourceLanguage.PYTHON, root)), List.of(), List.of());

        Map<SourceLanguage, AtomicInteger> executions = new EnumMap<>(SourceLanguage.class);
        SourceCodeParserRegistry registry = new SourceCodeParserRegistry(List.of(
                parser(SourceLanguage.JAVA, executions),
                parser(SourceLanguage.TYPESCRIPT, executions),
                parser(SourceLanguage.PYTHON, executions)));
        InMemorySourceCodeIncrementalParseCache cache = new InMemorySourceCodeIncrementalParseCache(16);
        SourceCodeProjectParserUseCase useCase = new SourceCodeProjectParserUseCase(
                ignored -> scan, registry, new ParsedCodeProjectNormalizer(), null, cache);
        SourceCodeImportRequest request = SourceCodeImportRequest.flexible(temp);

        ParsedCodeProject first = useCase.parse(request);
        ParsedCodeProject second = useCase.parse(request);

        assertEquals(3, first.types().size());
        assertEquals(3, second.types().size());
        assertEquals(1, executions.get(SourceLanguage.JAVA).get());
        assertEquals(1, executions.get(SourceLanguage.TYPESCRIPT).get());
        assertEquals(1, executions.get(SourceLanguage.PYTHON).get());
        assertEquals(3, cache.stats().hits());
        assertEquals(3, cache.stats().misses());

        Files.writeString(javaFile, "class App { int revision = 2; }\n");
        ParsedCodeProject third = useCase.parse(request);

        assertEquals(3, third.types().size());
        assertEquals(2, executions.get(SourceLanguage.JAVA).get());
        assertEquals(1, executions.get(SourceLanguage.TYPESCRIPT).get());
        assertEquals(1, executions.get(SourceLanguage.PYTHON).get());
        assertEquals(5, cache.stats().hits());
        assertEquals(4, cache.stats().misses());
        assertTrue(cache.stats().hitRatio() > 0.5d);
    }

    @Test
    void shouldEvictLeastRecentlyUsedEntriesAndAllowExplicitRootInvalidation() throws Exception {
        InMemorySourceCodeIncrementalParseCache cache = new InMemorySourceCodeIncrementalParseCache(2);
        Map<SourceLanguage, AtomicInteger> executions = new EnumMap<>(SourceLanguage.class);
        SourceCodeParserPort parser = parser(SourceLanguage.JAVA, executions);

        cache.getOrCompute(requestFor("a", write("a/A.java", "class A {}\n"), SourceLanguage.JAVA),
                parser.capabilityFor(SourceLanguage.JAVA, SourceLanguageVersion.flexible(SourceLanguage.JAVA)),
                () -> parser.parse(requestFor("a", temp.resolve("a/A.java"), SourceLanguage.JAVA)));
        cache.getOrCompute(requestFor("b", write("b/B.java", "class B {}\n"), SourceLanguage.JAVA),
                parser.capabilityFor(SourceLanguage.JAVA, SourceLanguageVersion.flexible(SourceLanguage.JAVA)),
                () -> parser.parse(requestFor("b", temp.resolve("b/B.java"), SourceLanguage.JAVA)));
        cache.getOrCompute(requestFor("c", write("c/C.java", "class C {}\n"), SourceLanguage.JAVA),
                parser.capabilityFor(SourceLanguage.JAVA, SourceLanguageVersion.flexible(SourceLanguage.JAVA)),
                () -> parser.parse(requestFor("c", temp.resolve("c/C.java"), SourceLanguage.JAVA)));

        assertEquals(1, cache.stats().evictions());
        assertEquals(2, cache.stats().entries());
        cache.invalidateSourceRoot("b");
        assertEquals(1, cache.stats().entries());
        cache.clear();
        assertEquals(0, cache.stats().entries());
    }


    @Test
    void shouldBypassEntriesThatExceedRetentionBudget() throws Exception {
        InMemorySourceCodeIncrementalParseCache cache = new InMemorySourceCodeIncrementalParseCache(8, 1);
        Map<SourceLanguage, AtomicInteger> executions = new EnumMap<>(SourceLanguage.class);
        SourceCodeParserPort parser = parser(SourceLanguage.JAVA, executions);
        Path file = write("budget/Heavy.java", "class Heavy {}\n");
        SourceCodeParseRequest request = requestFor("budget", file, SourceLanguage.JAVA);

        cache.getOrCompute(request,
                parser.capabilityFor(SourceLanguage.JAVA, SourceLanguageVersion.flexible(SourceLanguage.JAVA)),
                () -> parser.parse(request));

        assertEquals(0, cache.stats().entries());
        assertEquals(1, cache.stats().bypasses());
        assertEquals(0, cache.stats().retainedModelItems());
    }

    private SourceCodeParserPort parser(SourceLanguage language, Map<SourceLanguage, AtomicInteger> executions) {
        executions.computeIfAbsent(language, ignored -> new AtomicInteger());
        return new SourceCodeParserPort() {
            @Override
            public boolean supports(SourceLanguage requested, SourceLanguageVersion version) {
                return requested == language;
            }

            @Override
            public ParsedCodeProject parse(SourceCodeParseRequest request) {
                executions.get(language).incrementAndGet();
                String simple = switch (language) {
                    case JAVA -> "JavaType";
                    case TYPESCRIPT -> "TypeScriptType";
                    case PYTHON -> "PythonType";
                    default -> "Type";
                };
                ParsedCodeModule module = new ParsedCodeModule(request.sourceRoot().id() + ":" + language.id(),
                        request.sourceRoot().id(), language.id(), language.displayName(), Path.of(language.id()));
                ParsedCodeType type = new ParsedCodeType(request.sourceRoot().id() + ":" + language.id() + ":" + simple,
                        request.sourceRoot().id(), module.id(), language.id() + "." + simple, simple,
                        ParsedCodeTypeKind.CLASS, request.files().getFirst().relativePath(), language.id(),
                        List.of(), List.of(), Map.of(ParsedCodeMetadataKeys.LANGUAGE, language.id()));
                return new ParsedCodeProject(request.sourceRoot().displayName(),
                        List.of(ParsedCodeSourceRoot.from(request.sourceRoot())), List.of(module), List.of(type),
                        List.of(), List.of());
            }
        };
    }

    private SourceCodeParseRequest requestFor(String rootId, Path file, SourceLanguage language) {
        SourceRoot root = new SourceRoot(rootId, rootId, file.getParent(), SourceRootKind.UNKNOWN,
                List.of(SourceLanguageVersion.flexible(language)));
        return new SourceCodeParseRequest(root, SourceLanguageVersion.flexible(language),
                List.of(new SourceFileCandidate(file, file.getFileName(), language, rootId)));
    }

    private SourceFileCandidate candidate(Path file, SourceLanguage language, SourceRoot root) {
        return new SourceFileCandidate(file, temp.relativize(file), language, root.id());
    }

    private Path write(String relative, String content) throws Exception {
        Path target = temp.resolve(relative);
        Files.createDirectories(target.getParent());
        Files.writeString(target, content);
        return target;
    }
}
