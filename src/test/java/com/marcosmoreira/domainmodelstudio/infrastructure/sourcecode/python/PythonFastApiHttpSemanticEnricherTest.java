package com.marcosmoreira.domainmodelstudio.infrastructure.sourcecode.python;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertTrue;

import com.marcosmoreira.domainmodelstudio.application.sourcecode.ParsedCodeMetadataKeys;
import com.marcosmoreira.domainmodelstudio.application.sourcecode.ParsedCodeTypeRole;
import com.marcosmoreira.domainmodelstudio.application.sourcecode.SourceCodeParseRequest;
import com.marcosmoreira.domainmodelstudio.application.sourcecode.SourceFileCandidate;
import com.marcosmoreira.domainmodelstudio.application.sourcecode.SourceLanguage;
import com.marcosmoreira.domainmodelstudio.application.sourcecode.SourceLanguageVersion;
import com.marcosmoreira.domainmodelstudio.application.sourcecode.SourceRoot;
import com.marcosmoreira.domainmodelstudio.application.sourcecode.SourceRootKind;
import java.nio.file.Files;
import java.nio.file.Path;
import java.util.List;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.io.TempDir;

class PythonFastApiHttpSemanticEnricherTest {

    @TempDir
    Path tempDir;

    @Test
    void extractsFastApiAndRouterEndpointsWithImportAndConstructorProvenance() throws Exception {
        Path file = Files.writeString(tempDir.resolve("api.py"), """
                from fastapi import FastAPI, APIRouter as Router

                app = FastAPI()
                router = Router(prefix="/api")

                @router.get("/products/{id}")
                async def product(id: int) -> dict:
                    return {"id": id}

                @app.post("/health")
                def health() -> dict:
                    return {"ok": True}
                """);

        var project = parse(file);
        var controller = project.types().stream()
                .filter(type -> type.metadata().containsKey(ParsedCodeMetadataKeys.API_ENDPOINTS))
                .findFirst().orElseThrow();

        assertEquals(ParsedCodeTypeRole.BACKEND_CONTROLLER.id(),
                controller.metadata().get(ParsedCodeMetadataKeys.ROLE));
        assertEquals("GET /api/products/{id};POST /health",
                controller.metadata().get(ParsedCodeMetadataKeys.API_ENDPOINTS));
        assertEquals("fastapi", controller.metadata().get(ParsedCodeMetadataKeys.FRAMEWORK_HINT));
        assertTrue(controller.hasFrameworkFacet("fastapi", "http-controller"));
        assertTrue(controller.hasStereotype("fastapi"));
        assertTrue(controller.members().stream().anyMatch(member -> member.name().equals("product")
                && member.metadata().getOrDefault("python.moduleFunction", "").equals("true")));
    }

    @Test
    void rejectsSameNamedFactoriesWithoutFastApiImportProvenance() throws Exception {
        Path file = Files.writeString(tempDir.resolve("fake.py"), """
                from custom_web import FastAPI, APIRouter

                app = FastAPI()
                router = APIRouter(prefix="/api")

                @router.get("/products")
                def products():
                    return []
                """);

        var project = parse(file);
        assertTrue(project.types().stream().noneMatch(type ->
                type.metadata().containsKey(ParsedCodeMetadataKeys.API_ENDPOINTS)));
    }

    private com.marcosmoreira.domainmodelstudio.application.sourcecode.ParsedCodeProject parse(Path file) {
        var version = SourceLanguageVersion.hinted(SourceLanguage.PYTHON, "3.13");
        var root = new SourceRoot("py", "Python", tempDir, SourceRootKind.BACKEND, List.of(version));
        return new PythonEngineContractSourceCodeParserAdapter().parse(new SourceCodeParseRequest(
                root, version, List.of(new SourceFileCandidate(
                        file, tempDir.relativize(file), SourceLanguage.PYTHON, root.id()))));
    }
}
