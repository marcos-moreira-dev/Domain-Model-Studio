package com.marcosmoreira.domainmodelstudio.regression;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertFalse;
import static org.junit.jupiter.api.Assertions.assertTrue;

import com.marcosmoreira.domainmodelstudio.application.sourcecode.ParsedCodeProject;
import com.marcosmoreira.domainmodelstudio.application.sourcecode.ParsedCodeProjectNormalizer;
import com.marcosmoreira.domainmodelstudio.application.sourcecode.SourceCodeImportRequest;
import com.marcosmoreira.domainmodelstudio.application.sourcecode.SourceCodeParseRequest;
import com.marcosmoreira.domainmodelstudio.application.sourcecode.SourceCodeParserRegistry;
import com.marcosmoreira.domainmodelstudio.application.sourcecode.SourceCodeProjectParserUseCase;
import com.marcosmoreira.domainmodelstudio.application.sourcecode.SourceFileCandidate;
import com.marcosmoreira.domainmodelstudio.application.sourcecode.SourceLanguage;
import com.marcosmoreira.domainmodelstudio.application.sourcecode.SourceLanguageVersion;
import com.marcosmoreira.domainmodelstudio.application.sourcecode.SourceRoot;
import com.marcosmoreira.domainmodelstudio.application.sourcecode.SourceRootKind;
import com.marcosmoreira.domainmodelstudio.application.umlclass.SourceCodeToUmlClassDiagramMapper;
import com.marcosmoreira.domainmodelstudio.infrastructure.sourcecode.FileSystemSourceDirectoryScanner;
import com.marcosmoreira.domainmodelstudio.infrastructure.sourcecode.java.JavaSourceCodeParserAdapter;
import com.marcosmoreira.domainmodelstudio.infrastructure.sourcecode.python.PythonEngineContractSourceCodeParserAdapter;
import com.marcosmoreira.domainmodelstudio.infrastructure.sourcecode.typescript.TypeScriptSourceCodeParserAdapter;
import com.marcosmoreira.domainmodelstudio.infrastructure.sourcecode.typescript.compilerapi.DefaultTypeScriptCompilerApiRuntimeLocator;
import com.marcosmoreira.domainmodelstudio.infrastructure.sourcecode.typescript.compilerapi.TypeScriptCompilerApiSourceCodeParserAdapter;
import java.io.IOException;
import java.nio.file.Files;
import java.nio.file.Path;
import java.util.List;
import org.junit.jupiter.api.Assumptions;
import org.junit.jupiter.api.Test;

/**
 * Golden snapshots v2 de la Tanda 038.
 *
 * <p>Congelan salidas reales en cuatro fronteras: backend por lenguaje/versión,
 * modelo neutral enriquecido y proyección UML. Los snapshots son textuales,
 * ordenados y libres de fecha documental o rutas absolutas del checkout.</p>
 */
class Tanda038GoldenSnapshotsTest {
    private static final Path CORPUS = Path.of("src/test/resources/source-import-corpus/golden-snapshots-v2")
            .toAbsolutePath().normalize();
    private static final Path EXPECTED = CORPUS.resolve("expected");

    @Test
    void java21JavacAstSnapshotShouldRemainStable() throws Exception {
        ParsedCodeProject backend = javaBackendProject(CORPUS.resolve("java/src/main/java"));
        ParsedCodeProject neutral = new ParsedCodeProjectNormalizer().normalize(backend);

        assertSnapshot("java-21-ast.backend.snap", SourceCodeGoldenSnapshot.neutral(backend));
        assertSnapshot("java-21-ast.neutral.snap", SourceCodeGoldenSnapshot.neutral(neutral));
        assertTrue(backend.types().stream().allMatch(type -> "jdk-javac-ast".equals(type.metadata().get("parserEngine"))));
    }

    @Test
    void typeScriptLexicalFallbackSnapshotShouldRemainStable() throws Exception {
        ParsedCodeProject backend = typeScriptLexicalBackendProject(CORPUS.resolve("typescript"));
        ParsedCodeProject neutral = new ParsedCodeProjectNormalizer().normalize(backend);

        assertSnapshot("typescript-lexical.backend.snap", SourceCodeGoldenSnapshot.neutral(backend));
        assertSnapshot("typescript-lexical.neutral.snap", SourceCodeGoldenSnapshot.neutral(neutral));
        assertTrue(backend.types().stream().allMatch(type ->
                "typescript-structured-lexical-model-extractor".equals(type.metadata().get("parserEngine"))));
    }

    @Test
    void typeScriptCompilerApi583SnapshotShouldRemainStableWhenThatBackendExists() throws Exception {
        Path rootPath = CORPUS.resolve("typescript");
        DefaultTypeScriptCompilerApiRuntimeLocator locator = new DefaultTypeScriptCompilerApiRuntimeLocator();
        var runtime = locator.locate(rootPath);
        Assumptions.assumeTrue(runtime.isPresent(), "Requiere Node.js + TypeScript Compiler API resoluble.");
        Assumptions.assumeTrue("5.8.3".equals(runtime.orElseThrow().compilerVersion()),
                "El golden certificado de esta tanda corresponde a TypeScript Compiler API 5.8.3.");

        SourceLanguageVersion version = SourceLanguageVersion.hinted(SourceLanguage.TYPESCRIPT, "5.8");
        SourceRoot root = new SourceRoot("ts", "TypeScript", rootPath, SourceRootKind.FRONTEND, List.of(version));
        var parser = new TypeScriptCompilerApiSourceCodeParserAdapter(locator);
        ParsedCodeProject backend = parser.parse(new SourceCodeParseRequest(
                root, version, candidates(rootPath, root.id(), SourceLanguage.TYPESCRIPT, ".ts")));
        ParsedCodeProject neutral = new ParsedCodeProjectNormalizer().normalize(backend);

        assertSnapshot("typescript-compiler-api.backend.snap", SourceCodeGoldenSnapshot.neutral(backend));
        assertSnapshot("typescript-compiler-api.neutral.snap", SourceCodeGoldenSnapshot.neutral(neutral));
        assertTrue(backend.types().stream().allMatch(type -> "typescript-compiler-api".equals(type.metadata().get("parserEngine"))));
    }

    @Test
    void python313AstSnapshotShouldRemainStableWhenCertifiedRuntimeExists() throws Exception {
        Path rootPath = CORPUS.resolve("python");
        SourceLanguageVersion version = SourceLanguageVersion.hinted(SourceLanguage.PYTHON, "3.13");
        SourceRoot root = new SourceRoot("py", "Python", rootPath, SourceRootKind.BACKEND, List.of(version));
        var parser = new PythonEngineContractSourceCodeParserAdapter();
        Assumptions.assumeTrue(parser.supports(SourceLanguage.PYTHON, version),
                "Requiere runtime Python capaz de analizar sintaxis 3.13.");

        ParsedCodeProject backend = parser.parse(new SourceCodeParseRequest(
                root, version, candidates(rootPath, root.id(), SourceLanguage.PYTHON, ".py")));
        ParsedCodeProject neutral = new ParsedCodeProjectNormalizer().normalize(backend);

        assertSnapshot("python-3.13-ast.backend.snap", SourceCodeGoldenSnapshot.neutral(backend));
        assertSnapshot("python-3.13-ast.neutral.snap", SourceCodeGoldenSnapshot.neutral(neutral));
        assertTrue(backend.types().stream().allMatch(type -> "python-stdlib-ast".equals(type.metadata().get("parserEngine"))));
    }

    @Test
    void semanticFullstackSnapshotShouldFreezeEnrichmentAndUmlProjection() throws Exception {
        ParsedCodeProject project = semanticFullstackProject();
        String neutral = SourceCodeGoldenSnapshot.neutral(project);
        String uml = SourceCodeGoldenSnapshot.uml(new SourceCodeToUmlClassDiagramMapper().map(project));

        assertSnapshot("fullstack-semantic.neutral.snap", neutral);
        assertSnapshot("fullstack-semantic.uml.snap", uml);
        assertFalse(uml.contains("documentDate="), "La fecha documental no pertenece al contrato golden determinista.");
    }

    @Test
    void snapshotSerializationShouldBeDeterministicAndHideAbsoluteCheckoutPaths() throws Exception {
        ParsedCodeProject project = javaBackendProject(CORPUS.resolve("java/src/main/java"));

        String first = SourceCodeGoldenSnapshot.neutral(project);
        String second = SourceCodeGoldenSnapshot.neutral(project);

        assertEquals(first, second);
        assertFalse(first.contains(CORPUS.toAbsolutePath().normalize().toString().replace('\\', '/')),
                "El golden no debe depender de la ruta absoluta del checkout.");
    }

    private static ParsedCodeProject javaBackendProject(Path rootPath) throws Exception {
        SourceLanguageVersion version = SourceLanguageVersion.hinted(SourceLanguage.JAVA, "21");
        SourceRoot root = new SourceRoot("java21", "Java 21", rootPath, SourceRootKind.BACKEND, List.of(version));
        return new JavaSourceCodeParserAdapter().parse(new SourceCodeParseRequest(
                root, version, candidates(rootPath, root.id(), SourceLanguage.JAVA, ".java")));
    }

    private static ParsedCodeProject typeScriptLexicalBackendProject(Path rootPath) throws Exception {
        SourceLanguageVersion version = SourceLanguageVersion.hinted(SourceLanguage.TYPESCRIPT, "5.8");
        SourceRoot root = new SourceRoot("ts", "TypeScript", rootPath, SourceRootKind.FRONTEND, List.of(version));
        return new TypeScriptSourceCodeParserAdapter().parse(new SourceCodeParseRequest(
                root, version, candidates(rootPath, root.id(), SourceLanguage.TYPESCRIPT, ".ts")));
    }

    private static ParsedCodeProject semanticFullstackProject() {
        SourceCodeProjectParserUseCase useCase = new SourceCodeProjectParserUseCase(
                new FileSystemSourceDirectoryScanner(),
                new SourceCodeParserRegistry(List.of(
                        new JavaSourceCodeParserAdapter(),
                        new TypeScriptSourceCodeParserAdapter())),
                new ParsedCodeProjectNormalizer());
        return useCase.parse(SourceCodeImportRequest.flexible(Path.of(
                "src/test/resources/source-import-corpus/fullstack-spring-angular")));
    }

    private static List<SourceFileCandidate> candidates(
            Path root,
            String rootId,
            SourceLanguage language,
            String suffix
    ) throws IOException {
        try (var stream = Files.walk(root)) {
            return stream.filter(Files::isRegularFile)
                    .filter(path -> path.getFileName().toString().endsWith(suffix))
                    .sorted()
                    .map(path -> new SourceFileCandidate(path, root.relativize(path), language, rootId))
                    .toList();
        }
    }

    private static void assertSnapshot(String name, String actual) throws IOException {
        String expected = Files.readString(EXPECTED.resolve(name));
        assertEquals(expected.replace("\r\n", "\n"), actual.replace("\r\n", "\n"),
                () -> "Drift detectado en golden snapshot: " + name);
    }
}
