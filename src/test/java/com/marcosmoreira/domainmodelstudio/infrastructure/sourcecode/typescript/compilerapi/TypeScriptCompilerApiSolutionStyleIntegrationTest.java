package com.marcosmoreira.domainmodelstudio.infrastructure.sourcecode.typescript.compilerapi;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertFalse;
import static org.junit.jupiter.api.Assertions.assertTrue;

import com.marcosmoreira.domainmodelstudio.application.sourcecode.ParsedCodeMetadataKeys;
import com.marcosmoreira.domainmodelstudio.application.sourcecode.ParsedCodeProject;
import com.marcosmoreira.domainmodelstudio.application.sourcecode.ParsedCodeProjectNormalizer;
import com.marcosmoreira.domainmodelstudio.application.sourcecode.SourceCodeImportProgressListener;
import com.marcosmoreira.domainmodelstudio.application.sourcecode.SourceCodeParseRequest;
import com.marcosmoreira.domainmodelstudio.application.sourcecode.SourceFileCandidate;
import com.marcosmoreira.domainmodelstudio.application.sourcecode.SourceLanguage;
import com.marcosmoreira.domainmodelstudio.application.sourcecode.SourceLanguageVersion;
import com.marcosmoreira.domainmodelstudio.application.sourcecode.SourceRoot;
import com.marcosmoreira.domainmodelstudio.application.sourcecode.SourceRootKind;
import com.marcosmoreira.domainmodelstudio.application.sourcecode.capability.SourceCodeParserCapabilityRequest;
import java.nio.file.Files;
import java.nio.file.Path;
import java.util.List;
import org.junit.jupiter.api.Assumptions;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.io.TempDir;

class TypeScriptCompilerApiSolutionStyleIntegrationTest {
    @TempDir
    Path tempDir;

    @Test
    void solutionStyleShouldAnalyzeEachRequestedFileWithItsOwningTsconfig() throws Exception {
        Path web = tempDir.resolve("apps/web");
        Path core = tempDir.resolve("libs/core");
        Files.createDirectories(web.resolve("src"));
        Files.createDirectories(core.resolve("src"));
        Files.writeString(tempDir.resolve("tsconfig.json"), """
                {
                  "files": [],
                  "references": [
                    { "path": "./apps/web" },
                    { "path": "./libs/core" }
                  ]
                }
                """);
        Files.writeString(web.resolve("tsconfig.json"), """
                {
                  "compilerOptions": {
                    "composite": true,
                    "target": "ES2022",
                    "module": "ESNext",
                    "moduleResolution": "Bundler",
                    "jsx": "react-jsx",
                    "baseUrl": ".",
                    "paths": { "@core/*": ["../../libs/core/src/*"] }
                  },
                  "include": ["src/**/*.ts", "src/**/*.tsx"],
                  "references": [{ "path": "../../libs/core" }]
                }
                """);
        Files.writeString(core.resolve("tsconfig.json"), """
                {
                  "compilerOptions": {
                    "composite": true,
                    "declaration": true,
                    "target": "ES2020",
                    "module": "CommonJS",
                    "moduleResolution": "Node"
                  },
                  "include": ["src/**/*.ts"]
                }
                """);
        Path model = Files.writeString(core.resolve("src/model.ts"),
                "export interface CoreModel { id: string; }\n");
        Path service = Files.writeString(web.resolve("src/service.ts"), """
                import { CoreModel } from '@core/model';
                export class WebService { model!: CoreModel; }
                """);
        Path view = Files.writeString(web.resolve("src/view.tsx"), """
                export interface Props { title: string; }
                export const View = (props: Props) => <section>{props.title}</section>;
                """);

        ParsedCodeProject project = parse(tempDir, List.of(
                candidate(service, "apps/web/src/service.ts"),
                candidate(view, "apps/web/src/view.tsx"),
                candidate(model, "libs/core/src/model.ts")
        ));

        var webService = type(project, "WebService");
        var coreModel = type(project, "CoreModel");
        assertEquals("MULTI_TSCONFIG",
                webService.metadata().get(ParsedCodeMetadataKeys.TYPESCRIPT_PROJECT_CONFIG_MODE));
        assertEquals("2", webService.metadata().get(ParsedCodeMetadataKeys.TYPESCRIPT_PROGRAM_CONTEXT_COUNT));
        assertTrue(webService.metadata().get(ParsedCodeMetadataKeys.TYPESCRIPT_CONFIG_PATH)
                .replace('\\', '/').endsWith("/apps/web/tsconfig.json"));
        assertTrue(coreModel.metadata().get(ParsedCodeMetadataKeys.TYPESCRIPT_CONFIG_PATH)
                .replace('\\', '/').endsWith("/libs/core/tsconfig.json"));
        assertTrue(webService.metadata().get(ParsedCodeMetadataKeys.TYPESCRIPT_SOLUTION_CONFIG_PATH)
                .replace('\\', '/').endsWith("/tsconfig.json"));
        assertEquals("Bundler", webService.metadata().get(ParsedCodeMetadataKeys.TYPESCRIPT_MODULE_RESOLUTION));
        assertEquals("Node10", coreModel.metadata().get(ParsedCodeMetadataKeys.TYPESCRIPT_MODULE_RESOLUTION));
        assertEquals("ReactJSX", webService.metadata().get(ParsedCodeMetadataKeys.TYPESCRIPT_JSX_MODE));
        assertTrue(webService.imports().stream().anyMatch(parsedImport -> parsedImport.alias().equals("CoreModel")
                && parsedImport.qualifiedName().equals("libs.core.src.CoreModel")));
        assertEquals("apps.web.src.WebService", webService.qualifiedName());
        assertEquals("libs.core.src.CoreModel", coreModel.qualifiedName());

        ParsedCodeProject normalized = new ParsedCodeProjectNormalizer().normalize(project);
        assertTrue(normalized.relations().stream().anyMatch(relation -> relation.sourceTypeId().equals(webService.id())
                && "libs.core.src.CoreModel".equals(
                relation.metadata().get(ParsedCodeMetadataKeys.TARGET_QUALIFIED_NAME))));
    }

    @Test
    void identicalPathAliasShouldResolveInsideTheOwningProgramContext() throws Exception {
        Path a = tempDir.resolve("apps/a");
        Path b = tempDir.resolve("apps/b");
        Files.createDirectories(a.resolve("src/models"));
        Files.createDirectories(b.resolve("src/models"));
        Files.writeString(tempDir.resolve("tsconfig.json"), """
                { "files": [], "references": [{"path":"./apps/a"},{"path":"./apps/b"}] }
                """);
        Files.writeString(a.resolve("tsconfig.json"), configWithLocalAlias());
        Files.writeString(b.resolve("tsconfig.json"), configWithLocalAlias());
        Path aModel = Files.writeString(a.resolve("src/models/user.ts"), "export interface User { a: string; }\n");
        Path bModel = Files.writeString(b.resolve("src/models/user.ts"), "export interface User { b: number; }\n");
        Path aService = Files.writeString(a.resolve("src/service.ts"), """
                import { User } from '@model/user';
                export class AService { user!: User; }
                """);
        Path bService = Files.writeString(b.resolve("src/service.ts"), """
                import { User } from '@model/user';
                export class BService { user!: User; }
                """);

        ParsedCodeProject project = parse(tempDir, List.of(
                candidate(aModel, "apps/a/src/models/user.ts"), candidate(aService, "apps/a/src/service.ts"),
                candidate(bModel, "apps/b/src/models/user.ts"), candidate(bService, "apps/b/src/service.ts")
        ));
        var aType = type(project, "AService");
        var bType = type(project, "BService");
        assertTrue(aType.imports().stream().anyMatch(value -> value.qualifiedName().equals("apps.a.src.models.User")));
        assertTrue(bType.imports().stream().anyMatch(value -> value.qualifiedName().equals("apps.b.src.models.User")));

        ParsedCodeProject normalized = new ParsedCodeProjectNormalizer().normalize(project);
        assertTrue(normalized.relations().stream().anyMatch(relation -> relation.sourceTypeId().equals(aType.id())
                && "apps.a.src.models.User".equals(relation.metadata().get(ParsedCodeMetadataKeys.TARGET_QUALIFIED_NAME))));
        assertTrue(normalized.relations().stream().anyMatch(relation -> relation.sourceTypeId().equals(bType.id())
                && "apps.b.src.models.User".equals(relation.metadata().get(ParsedCodeMetadataKeys.TARGET_QUALIFIED_NAME))));
    }

    @Test
    void nestedReferenceShouldSelectTheDeepestOwningConfig() throws Exception {
        Path shell = tempDir.resolve("packages/shell");
        Path feature = shell.resolve("features/orders");
        Files.createDirectories(shell.resolve("src"));
        Files.createDirectories(feature.resolve("src"));
        Files.writeString(tempDir.resolve("tsconfig.json"),
                "{ \"files\": [], \"references\": [{\"path\":\"./packages/shell\"}] }");
        Files.writeString(shell.resolve("tsconfig.json"), """
                {
                  "compilerOptions": { "composite": true, "target": "ES2022", "module": "ESNext" },
                  "include": ["src/**/*.ts"],
                  "references": [{ "path": "./features/orders" }]
                }
                """);
        Files.writeString(feature.resolve("tsconfig.json"), """
                {
                  "compilerOptions": {
                    "composite": true,
                    "target": "ES2022",
                    "module": "ESNext",
                    "moduleResolution": "Bundler",
                    "baseUrl": ".",
                    "paths": { "@orders/*": ["src/*"] }
                  },
                  "include": ["src/**/*.ts"]
                }
                """);
        Path order = Files.writeString(feature.resolve("src/order.ts"), "export class Order {}\n");

        ParsedCodeProject project = parse(tempDir,
                List.of(candidate(order, "packages/shell/features/orders/src/order.ts")));
        var orderType = type(project, "Order");

        assertTrue(orderType.metadata().get(ParsedCodeMetadataKeys.TYPESCRIPT_CONFIG_PATH)
                .replace('\\', '/').endsWith("/packages/shell/features/orders/tsconfig.json"));
        assertTrue(orderType.metadata().get(ParsedCodeMetadataKeys.TYPESCRIPT_PATH_ALIASES)
                .contains("@orders/*=>src/*"));
    }

    @Test
    void malformedReferencedConfigShouldNotBlankValidOrFallbackRequestedFiles() throws Exception {
        Path good = tempDir.resolve("good");
        Path bad = tempDir.resolve("bad");
        Files.createDirectories(good.resolve("src"));
        Files.createDirectories(bad.resolve("src"));
        Files.writeString(tempDir.resolve("tsconfig.json"), """
                { "files": [], "references": [{"path":"./good"},{"path":"./bad"}] }
                """);
        Files.writeString(good.resolve("tsconfig.json"), """
                { "compilerOptions": {"composite":true,"target":"ES2022"}, "include":["src/**/*.ts"] }
                """);
        Files.writeString(bad.resolve("tsconfig.json"), "{ \"compilerOptions\": { \"target\": \"ES2022\" }, ");
        Path goodFile = Files.writeString(good.resolve("src/good.ts"), "export class Good {}\n");
        Path badFile = Files.writeString(bad.resolve("src/bad.ts"), "export class Bad {}\n");

        ParsedCodeProject project = parse(tempDir, List.of(
                candidate(goodFile, "good/src/good.ts"), candidate(badFile, "bad/src/bad.ts")
        ));

        assertTrue(project.types().stream().anyMatch(type -> type.simpleName().equals("Good")));
        assertTrue(project.types().stream().anyMatch(type -> type.simpleName().equals("Bad")),
                "Un config referenciado roto no debe convertir el archivo solicitado en salida vacía.");
        assertTrue(project.warnings().stream().anyMatch(warning -> warning.contains("tsconfig referenciado")
                || warning.contains("bad/tsconfig.json")));
    }

    @Test
    void singleRequestedChildOfSolutionShouldStillUseChildConfigInsteadOfEmptyRootConfig() throws Exception {
        Path web = tempDir.resolve("web");
        Path unused = tempDir.resolve("unused");
        Files.createDirectories(web.resolve("src"));
        Files.createDirectories(unused.resolve("src"));
        Files.writeString(tempDir.resolve("tsconfig.json"), """
                { "files": [], "references": [{"path":"./web"},{"path":"./unused"}] }
                """);
        Files.writeString(web.resolve("tsconfig.json"), """
                {
                  "compilerOptions": {"composite":true,"target":"ES2022","moduleResolution":"Bundler"},
                  "include":["src/**/*.ts"]
                }
                """);
        Files.writeString(unused.resolve("tsconfig.json"), """
                { "compilerOptions": {"composite":true,"target":"ES2020"}, "include":["src/**/*.ts"] }
                """);
        Path app = Files.writeString(web.resolve("src/app.ts"), "export class App {}\n");

        ParsedCodeProject project = parse(tempDir, List.of(candidate(app, "web/src/app.ts")));
        var appType = type(project, "App");

        assertEquals("MULTI_TSCONFIG", appType.metadata().get(ParsedCodeMetadataKeys.TYPESCRIPT_PROJECT_CONFIG_MODE));
        assertEquals("1", appType.metadata().get(ParsedCodeMetadataKeys.TYPESCRIPT_PROGRAM_CONTEXT_COUNT));
        assertTrue(appType.metadata().get(ParsedCodeMetadataKeys.TYPESCRIPT_CONFIG_PATH)
                .replace('\\', '/').endsWith("/web/tsconfig.json"));
        assertFalse(appType.metadata().get(ParsedCodeMetadataKeys.TYPESCRIPT_PROGRAM_CONTEXT_ID).isBlank());
    }

    @Test
    void cyclicProjectReferencesShouldBeBoundedAndStillProduceRequestedTypes() throws Exception {
        Path a = tempDir.resolve("a");
        Path b = tempDir.resolve("b");
        Files.createDirectories(a.resolve("src"));
        Files.createDirectories(b.resolve("src"));
        Files.writeString(tempDir.resolve("tsconfig.json"),
                "{ \"files\": [], \"references\": [{\"path\":\"./a\"},{\"path\":\"./b\"}] }");
        Files.writeString(a.resolve("tsconfig.json"), """
                { "compilerOptions":{"composite":true}, "include":["src/**/*.ts"], "references":[{"path":"../b"}] }
                """);
        Files.writeString(b.resolve("tsconfig.json"), """
                { "compilerOptions":{"composite":true}, "include":["src/**/*.ts"], "references":[{"path":"../a"}] }
                """);
        Path aFile = Files.writeString(a.resolve("src/a.ts"), "export class A {}\n");
        Path bFile = Files.writeString(b.resolve("src/b.ts"), "export class B {}\n");

        ParsedCodeProject project = parse(tempDir, List.of(
                candidate(aFile, "a/src/a.ts"), candidate(bFile, "b/src/b.ts")
        ));

        assertTrue(project.types().stream().anyMatch(type -> type.simpleName().equals("A")));
        assertTrue(project.types().stream().anyMatch(type -> type.simpleName().equals("B")));
        assertFalse(project.warnings().stream().anyMatch(warning -> warning.contains("límite conservador")),
                "Un ciclo pequeño debe cerrarse por identidad de config, no agotando el límite de seguridad.");
    }

    private static String configWithLocalAlias() {
        return """
                {
                  "compilerOptions": {
                    "composite": true,
                    "target": "ES2022",
                    "module": "ESNext",
                    "moduleResolution": "Bundler",
                    "baseUrl": ".",
                    "paths": { "@model/*": ["src/models/*"] }
                  },
                  "include": ["src/**/*.ts"]
                }
                """;
    }

    private static com.marcosmoreira.domainmodelstudio.application.sourcecode.ParsedCodeType type(
            ParsedCodeProject project, String simpleName) {
        return project.types().stream().filter(type -> type.simpleName().equals(simpleName)).findFirst().orElseThrow();
    }

    private ParsedCodeProject parse(Path sourceRootPath, List<SourceFileCandidate> files) {
        DefaultTypeScriptCompilerApiRuntimeLocator locator = new DefaultTypeScriptCompilerApiRuntimeLocator();
        var runtime = locator.locate(sourceRootPath);
        Assumptions.assumeTrue(runtime.isPresent(), "Este test requiere Node.js + módulo typescript resoluble.");
        SourceLanguageVersion version = SourceLanguageVersion.hinted(
                SourceLanguage.TYPESCRIPT, runtime.orElseThrow().compilerVersion());
        SourceRoot root = new SourceRoot("frontend", "Frontend", sourceRootPath,
                SourceRootKind.FRONTEND, List.of(version));
        TypeScriptCompilerApiSourceCodeParserAdapter parser = new TypeScriptCompilerApiSourceCodeParserAdapter(locator);
        var capability = parser.capabilityFor(new SourceCodeParserCapabilityRequest(
                SourceLanguage.TYPESCRIPT, version, root, null));
        return parser.parse(new SourceCodeParseRequest(
                root, version, files, SourceCodeImportProgressListener.NONE, null, capability));
    }

    private static SourceFileCandidate candidate(Path absolutePath, String relativePath) {
        return new SourceFileCandidate(absolutePath, Path.of(relativePath), SourceLanguage.TYPESCRIPT, "frontend");
    }
}
