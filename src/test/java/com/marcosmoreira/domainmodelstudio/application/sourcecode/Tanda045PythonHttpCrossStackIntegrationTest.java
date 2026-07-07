package com.marcosmoreira.domainmodelstudio.application.sourcecode;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertTrue;

import com.marcosmoreira.domainmodelstudio.infrastructure.sourcecode.java.JavaSourceCodeParserAdapter;
import com.marcosmoreira.domainmodelstudio.infrastructure.sourcecode.python.PythonEngineContractSourceCodeParserAdapter;
import com.marcosmoreira.domainmodelstudio.infrastructure.sourcecode.typescript.TypeScriptSourceCodeParserAdapter;
import java.nio.file.Files;
import java.nio.file.Path;
import java.util.ArrayList;
import java.util.List;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.io.TempDir;

class Tanda045PythonHttpCrossStackIntegrationTest {

    @TempDir
    Path tempDir;

    @Test
    void typescriptClientResolvesAgainstSpringAndFastApiEndpointsInSameNeutralProject() throws Exception {
        Path javaRoot = Files.createDirectories(tempDir.resolve("backend-java"));
        Path pythonRoot = Files.createDirectories(tempDir.resolve("backend-python"));
        Path tsRoot = Files.createDirectories(tempDir.resolve("frontend"));

        Path javaFile = Files.writeString(javaRoot.resolve("ProductController.java"), """
                import org.springframework.web.bind.annotation.*;
                @RestController
                @RequestMapping("/api")
                class ProductController {
                    @GetMapping("/products/{id}")
                    Object product() { return null; }
                }
                """);
        Path pyFile = Files.writeString(pythonRoot.resolve("payments.py"), """
                from fastapi import APIRouter
                router = APIRouter(prefix="/api")

                @router.get("/payments/{id}")
                async def payment(id: int) -> dict:
                    return {"id": id}
                """);
        Path tsFile = Files.writeString(tsRoot.resolve("api.service.ts"), """
                class ApiService {
                  product() { return this.http.get('/api/products/{id}'); }
                  payment() { return this.http.get('/api/payments/{id}'); }
                }
                """);

        var javaProject = parseJava(javaRoot, javaFile);
        var pythonProject = parsePython(pythonRoot, pyFile);
        var tsProject = parseTypeScript(tsRoot, tsFile);

        List<ParsedCodeSourceRoot> roots = new ArrayList<>();
        roots.addAll(javaProject.sourceRoots());
        roots.addAll(pythonProject.sourceRoots());
        roots.addAll(tsProject.sourceRoots());
        List<ParsedCodeModule> modules = new ArrayList<>();
        modules.addAll(javaProject.modules());
        modules.addAll(pythonProject.modules());
        modules.addAll(tsProject.modules());
        List<ParsedCodeType> types = new ArrayList<>();
        types.addAll(javaProject.types());
        types.addAll(pythonProject.types());
        types.addAll(tsProject.types());
        List<ParsedCodeRelation> explicit = new ArrayList<>();
        explicit.addAll(javaProject.relations());
        explicit.addAll(pythonProject.relations());
        explicit.addAll(tsProject.relations());

        var normalized = new ParsedCodeProjectNormalizer().normalize(new ParsedCodeProject(
                "full-stack", roots, modules, types, explicit, List.of()));

        var apiRelations = normalized.relations().stream()
                .filter(relation -> relation.kind() == ParsedCodeRelationKind.API_CALL)
                .toList();
        assertEquals(2, apiRelations.size());
        assertTrue(apiRelations.stream().anyMatch(relation -> relation.targetTypeName().equals("ProductController")
                && "GET".equals(relation.metadata().get(ParsedCodeMetadataKeys.API_HTTP_METHOD))));
        assertTrue(apiRelations.stream().anyMatch(relation -> relation.targetTypeName().endsWith("Module")
                && "/api/payments/{}".equals(relation.metadata().get(ParsedCodeMetadataKeys.API_PATH))));
        assertTrue(apiRelations.stream().allMatch(relation ->
                "true".equals(relation.metadata().get(ParsedCodeMetadataKeys.RESOLVED))));
    }

    private ParsedCodeProject parseJava(Path rootPath, Path file) {
        var version = SourceLanguageVersion.hinted(SourceLanguage.JAVA, "21");
        var root = new SourceRoot("java", "Java", rootPath, SourceRootKind.BACKEND, List.of(version));
        return new JavaSourceCodeParserAdapter().parse(new SourceCodeParseRequest(root, version,
                List.of(new SourceFileCandidate(file, rootPath.relativize(file), SourceLanguage.JAVA, root.id()))));
    }

    private ParsedCodeProject parsePython(Path rootPath, Path file) {
        var version = SourceLanguageVersion.hinted(SourceLanguage.PYTHON, "3.13");
        var root = new SourceRoot("python", "Python", rootPath, SourceRootKind.BACKEND, List.of(version));
        return new PythonEngineContractSourceCodeParserAdapter().parse(new SourceCodeParseRequest(root, version,
                List.of(new SourceFileCandidate(file, rootPath.relativize(file), SourceLanguage.PYTHON, root.id()))));
    }

    private ParsedCodeProject parseTypeScript(Path rootPath, Path file) {
        var version = SourceLanguageVersion.hinted(SourceLanguage.TYPESCRIPT, "5.8");
        var root = new SourceRoot("ts", "TypeScript", rootPath, SourceRootKind.FRONTEND, List.of(version));
        return new TypeScriptSourceCodeParserAdapter().parse(new SourceCodeParseRequest(root, version,
                List.of(new SourceFileCandidate(file, rootPath.relativize(file), SourceLanguage.TYPESCRIPT, root.id()))));
    }
}
