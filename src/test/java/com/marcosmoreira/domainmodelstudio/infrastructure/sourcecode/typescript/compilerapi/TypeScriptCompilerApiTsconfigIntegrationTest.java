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

class TypeScriptCompilerApiTsconfigIntegrationTest {
    @TempDir
    Path tempDir;

    @Test
    void tsconfigPathsShouldResolveAliasedImportsToInternalQualifiedTypes() throws Exception {
        Files.createDirectories(tempDir.resolve("src/domain"));
        Files.createDirectories(tempDir.resolve("src/app"));
        Files.writeString(tempDir.resolve("tsconfig.json"), """
                {
                  "compilerOptions": {
                    "target": "ES2022",
                    "module": "ESNext",
                    "moduleResolution": "Bundler",
                    "baseUrl": ".",
                    "paths": { "@domain/*": ["src/domain/*"] }
                  },
                  "include": ["src/**/*.ts"]
                }
                """);
        Path product = Files.writeString(tempDir.resolve("src/domain/product.ts"), """
                export interface Product { id: string; }
                """);
        Path service = Files.writeString(tempDir.resolve("src/app/service.ts"), """
                import { Product as DomainProduct } from '@domain/product';
                export class Service { product!: DomainProduct; }
                """);

        ParsedCodeProject project = parse(tempDir, List.of(
                candidate(product, "src/domain/product.ts", "frontend"),
                candidate(service, "src/app/service.ts", "frontend")
        ));

        var serviceType = project.types().stream()
                .filter(type -> type.simpleName().equals("Service"))
                .findFirst().orElseThrow();
        assertEquals("TSCONFIG", serviceType.metadata().get(ParsedCodeMetadataKeys.TYPESCRIPT_PROJECT_CONFIG_MODE));
        assertTrue(serviceType.metadata().get(ParsedCodeMetadataKeys.TYPESCRIPT_PATH_ALIASES).contains("@domain/*=>src/domain/*"));
        assertTrue(serviceType.imports().stream().anyMatch(parsedImport -> parsedImport.alias().equals("DomainProduct")
                && parsedImport.qualifiedName().equals("src.domain.Product")));

        ParsedCodeProject normalized = new ParsedCodeProjectNormalizer().normalize(project);
        assertTrue(normalized.relations().stream().anyMatch(relation -> relation.sourceTypeId().equals(serviceType.id())
                && "src.domain.Product".equals(relation.metadata().get(ParsedCodeMetadataKeys.TARGET_QUALIFIED_NAME))),
                "El alias de tsconfig debe terminar resolviendo la relación al tipo interno correcto.");
    }

    @Test
    void projectReferencesShouldBeRecordedAndAvailableForPathAliasResolution() throws Exception {
        Path shared = tempDir.resolve("shared");
        Path app = tempDir.resolve("app");
        Files.createDirectories(shared.resolve("src"));
        Files.createDirectories(app.resolve("src"));
        Files.writeString(shared.resolve("tsconfig.json"), """
                {
                  "compilerOptions": { "composite": true, "declaration": true, "target": "ES2022", "module": "ESNext" },
                  "include": ["src/**/*.ts"]
                }
                """);
        Files.writeString(app.resolve("tsconfig.json"), """
                {
                  "compilerOptions": {
                    "composite": true,
                    "target": "ES2022",
                    "module": "ESNext",
                    "moduleResolution": "Bundler",
                    "baseUrl": ".",
                    "paths": { "@shared/*": ["../shared/src/*"] }
                  },
                  "include": ["src/**/*.ts"],
                  "references": [{ "path": "../shared" }]
                }
                """);
        Files.writeString(shared.resolve("src/model.ts"), "export interface SharedModel { id: string; }\n");
        Path service = Files.writeString(app.resolve("src/service.ts"), """
                import { SharedModel } from '@shared/model';
                export class AppService { model!: SharedModel; }
                """);

        ParsedCodeProject project = parse(app, List.of(candidate(service, "src/service.ts", "frontend")));
        var appService = project.types().stream().filter(type -> type.simpleName().equals("AppService")).findFirst().orElseThrow();

        assertTrue(appService.metadata().get(ParsedCodeMetadataKeys.TYPESCRIPT_PROJECT_REFERENCES)
                .replace('\\', '/').contains("shared/tsconfig.json"));
        assertTrue(appService.imports().stream().anyMatch(parsedImport -> parsedImport.alias().equals("SharedModel")
                && parsedImport.qualifiedName().equals("src.SharedModel")),
                "El Compiler API debe resolver el símbolo importado dentro del proyecto referenciado.");
        assertEquals("2", appService.metadata().get(ParsedCodeMetadataKeys.TYPESCRIPT_CONTEXT_FILE_COUNT));
    }

    @Test
    void tsxShouldRespectJsxModeFromTsconfigAndRemainSyntacticallyClean() throws Exception {
        Files.createDirectories(tempDir.resolve("src"));
        Files.writeString(tempDir.resolve("tsconfig.json"), """
                {
                  "compilerOptions": {
                    "target": "ES2022",
                    "module": "ESNext",
                    "moduleResolution": "Bundler",
                    "jsx": "react-jsx"
                  },
                  "include": ["src/**/*.tsx"]
                }
                """);
        Path view = Files.writeString(tempDir.resolve("src/view.tsx"), """
                export type Props = { title: string };
                export class WidgetModel { props!: Props; }
                export const View = (props: Props) => <section>{props.title}</section>;
                """);

        ParsedCodeProject project = parse(tempDir, List.of(candidate(view, "src/view.tsx", "frontend")));

        assertTrue(project.types().stream().anyMatch(type -> type.simpleName().equals("Props")));
        var widget = project.types().stream().filter(type -> type.simpleName().equals("WidgetModel")).findFirst().orElseThrow();
        assertEquals("ReactJSX", widget.metadata().get(ParsedCodeMetadataKeys.TYPESCRIPT_JSX_MODE));
        assertFalse(project.warnings().stream().anyMatch(warning -> warning.contains("view.tsx:")),
                "Un TSX válido no debe producir diagnóstico sintáctico por ignorar jsx del tsconfig.");
    }

    @Test
    void tsxWithoutTsconfigShouldUseAuditableStandaloneModeInsteadOfBlankOutput() throws Exception {
        Path view = Files.writeString(tempDir.resolve("view.tsx"), """
                export interface Props { title: string; }
                export class ViewModel { props!: Props; }
                export const View = (props: Props) => <div>{props.title}</div>;
                """);

        ParsedCodeProject project = parse(tempDir, List.of(candidate(view, "view.tsx", "frontend")));

        var model = project.types().stream().filter(type -> type.simpleName().equals("ViewModel")).findFirst().orElseThrow();
        assertEquals("STANDALONE", model.metadata().get(ParsedCodeMetadataKeys.TYPESCRIPT_PROJECT_CONFIG_MODE));
        assertEquals("Preserve", model.metadata().get(ParsedCodeMetadataKeys.TYPESCRIPT_JSX_MODE));
    }

    @Test
    void malformedTsconfigShouldFallBackExplicitlyWithoutReturningBlankProject() throws Exception {
        Files.writeString(tempDir.resolve("tsconfig.json"), "{ \"compilerOptions\": { \"target\": \"ES2022\" }, ");
        Path file = Files.writeString(tempDir.resolve("sample.ts"), "export class Sample {}\n");

        ParsedCodeProject project = parse(tempDir, List.of(candidate(file, "sample.ts", "frontend")));

        var sample = project.types().stream().filter(type -> type.simpleName().equals("Sample")).findFirst().orElseThrow();
        assertEquals("STANDALONE_FALLBACK",
                sample.metadata().get(ParsedCodeMetadataKeys.TYPESCRIPT_PROJECT_CONFIG_MODE));
        assertTrue(project.warnings().stream().anyMatch(warning -> warning.contains("tsconfig")),
                "El fallo de configuración debe quedar explícito y no convertirse en lienzo vacío silencioso.");
    }

    @Test
    void namedLocalTsconfigShouldBeSelectedWhenCanonicalConfigDoesNotExist() throws Exception {
        Files.createDirectories(tempDir.resolve("src"));
        Files.writeString(tempDir.resolve("tsconfig.app.json"), """
                {
                  "compilerOptions": { "target": "ES2022", "module": "ESNext", "moduleResolution": "Bundler" },
                  "include": ["src/**/*.ts"]
                }
                """);
        Path file = Files.writeString(tempDir.resolve("src/app.ts"), "export class App {}\n");

        ParsedCodeProject project = parse(tempDir, List.of(candidate(file, "src/app.ts", "frontend")));
        var app = project.types().stream().filter(type -> type.simpleName().equals("App")).findFirst().orElseThrow();

        assertTrue(app.metadata().get(ParsedCodeMetadataKeys.TYPESCRIPT_CONFIG_PATH)
                .replace('\\', '/').endsWith("/tsconfig.app.json"));
        assertEquals("TSCONFIG", app.metadata().get(ParsedCodeMetadataKeys.TYPESCRIPT_PROJECT_CONFIG_MODE));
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

    private static SourceFileCandidate candidate(Path absolutePath, String relativePath, String rootId) {
        return new SourceFileCandidate(absolutePath, Path.of(relativePath), SourceLanguage.TYPESCRIPT, rootId);
    }
}
