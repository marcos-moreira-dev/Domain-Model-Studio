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

class TypeScriptCompilerApiCompositeReferenceIntegrationTest {
    @TempDir
    Path tempDir;

    @Test
    void unbuiltCompositeReferenceShouldRedirectMissingDeclarationToSource() throws Exception {
        Fixture fixture = createFixture(false, false);

        ParsedCodeProject project = parse(fixture.files());
        var service = type(project, "WebService");

        assertEquals("SOURCE_REDIRECT",
                service.metadata().get(ParsedCodeMetadataKeys.TYPESCRIPT_REFERENCE_RESOLUTION_MODE));
        assertEquals("1", service.metadata().get(ParsedCodeMetadataKeys.TYPESCRIPT_SOURCE_REDIRECT_COUNT));
        assertEquals("1", service.metadata().get(ParsedCodeMetadataKeys.TYPESCRIPT_UNBUILT_REFERENCE_COUNT));
        assertEquals("1", service.metadata().get(ParsedCodeMetadataKeys.TYPESCRIPT_COMPOSITE_REFERENCE_COUNT));
        assertTrue(service.imports().stream().anyMatch(value -> value.alias().equals("SharedModel")
                && value.qualifiedName().equals("libs.shared.src.SharedModel")));

        ParsedCodeProject normalized = new ParsedCodeProjectNormalizer().normalize(project);
        assertTrue(normalized.relations().stream().anyMatch(relation -> relation.sourceTypeId().equals(service.id())
                && "libs.shared.src.SharedModel".equals(
                relation.metadata().get(ParsedCodeMetadataKeys.TARGET_QUALIFIED_NAME))));
    }

    @Test
    void builtDeclarationShouldBeUsedWithoutLosingSourceIdentity() throws Exception {
        Fixture fixture = createFixture(true, false);

        ParsedCodeProject project = parse(fixture.files());
        var service = type(project, "WebService");

        assertEquals("DECLARATION_OUTPUT",
                service.metadata().get(ParsedCodeMetadataKeys.TYPESCRIPT_REFERENCE_RESOLUTION_MODE));
        assertEquals("0", service.metadata().get(ParsedCodeMetadataKeys.TYPESCRIPT_SOURCE_REDIRECT_COUNT));
        assertEquals("1", service.metadata().get(ParsedCodeMetadataKeys.TYPESCRIPT_DECLARATION_OUTPUT_COUNT));
        assertTrue(service.imports().stream().anyMatch(value -> value.alias().equals("SharedModel")
                && value.qualifiedName().equals("libs.shared.src.SharedModel")),
                "Un símbolo leído desde dist/*.d.ts debe conservar la identidad del source project cuando el mapping es inequívoco.");
    }

    @Test
    void disablingSourceRedirectShouldRemainExplicitAndConservative() throws Exception {
        Fixture fixture = createFixture(false, true);

        ParsedCodeProject project = parse(fixture.files());
        var service = type(project, "WebService");

        assertEquals("SOURCE_REDIRECT_DISABLED",
                service.metadata().get(ParsedCodeMetadataKeys.TYPESCRIPT_REFERENCE_RESOLUTION_MODE));
        assertEquals("0", service.metadata().get(ParsedCodeMetadataKeys.TYPESCRIPT_SOURCE_REDIRECT_COUNT));
        assertEquals("1", service.metadata().get(ParsedCodeMetadataKeys.TYPESCRIPT_UNBUILT_REFERENCE_COUNT));
        assertTrue(project.warnings().stream().anyMatch(value -> value.contains("deshabilita source redirects")));
        assertFalse(service.imports().stream().anyMatch(value -> value.qualifiedName().equals("libs.shared.src.SharedModel")),
                "DMS no debe contradecir disableSourceOfProjectReferenceRedirect.");
    }

    @Test
    void mixedBuiltAndUnbuiltReferencesShouldExposeMixedResolutionMode() throws Exception {
        Path app = tempDir.resolve("apps/web");
        Path built = tempDir.resolve("libs/built");
        Path live = tempDir.resolve("libs/live");
        Files.createDirectories(app.resolve("src"));
        Files.createDirectories(built.resolve("src"));
        Files.createDirectories(built.resolve("dist"));
        Files.createDirectories(live.resolve("src"));

        Files.writeString(tempDir.resolve("tsconfig.json"), """
                {"files":[],"references":[
                  {"path":"./apps/web"},{"path":"./libs/built"},{"path":"./libs/live"}
                ]}
                """);
        Files.writeString(built.resolve("tsconfig.json"), compositeConfig());
        Files.writeString(live.resolve("tsconfig.json"), compositeConfig());
        Files.writeString(app.resolve("tsconfig.json"), """
                {
                  "compilerOptions": {
                    "composite": true,
                    "target": "ES2022",
                    "module": "ESNext",
                    "moduleResolution": "Bundler",
                    "baseUrl": ".",
                    "paths": {
                      "@built/*": ["../../libs/built/dist/*"],
                      "@live/*": ["../../libs/live/dist/*"]
                    }
                  },
                  "include": ["src/**/*.ts"],
                  "references": [
                    {"path":"../../libs/built"},{"path":"../../libs/live"}
                  ]
                }
                """);

        Path builtSource = Files.writeString(built.resolve("src/model.ts"),
                "export interface BuiltModel { id: string; }\n");
        Files.writeString(built.resolve("dist/model.d.ts"),
                "export interface BuiltModel { id: string; }\n");
        Path liveSource = Files.writeString(live.resolve("src/model.ts"),
                "export interface LiveModel { id: string; }\n");
        Path servicePath = Files.writeString(app.resolve("src/service.ts"), """
                import { BuiltModel } from '@built/model';
                import { LiveModel } from '@live/model';
                export class WebService { built!: BuiltModel; live!: LiveModel; }
                """);

        ParsedCodeProject project = parse(List.of(
                candidate(servicePath, "apps/web/src/service.ts"),
                candidate(builtSource, "libs/built/src/model.ts"),
                candidate(liveSource, "libs/live/src/model.ts")
        ));
        var service = type(project, "WebService");

        assertEquals("MIXED", service.metadata().get(ParsedCodeMetadataKeys.TYPESCRIPT_REFERENCE_RESOLUTION_MODE));
        assertEquals("1", service.metadata().get(ParsedCodeMetadataKeys.TYPESCRIPT_SOURCE_REDIRECT_COUNT));
        assertEquals("1", service.metadata().get(ParsedCodeMetadataKeys.TYPESCRIPT_DECLARATION_OUTPUT_COUNT));
        assertTrue(service.imports().stream().anyMatch(value -> value.qualifiedName().equals("libs.built.src.BuiltModel")));
        assertTrue(service.imports().stream().anyMatch(value -> value.qualifiedName().equals("libs.live.src.LiveModel")));
    }

    private Fixture createFixture(boolean buildDeclaration, boolean disableRedirect) throws Exception {
        Path app = tempDir.resolve("apps/web");
        Path shared = tempDir.resolve("libs/shared");
        Files.createDirectories(app.resolve("src"));
        Files.createDirectories(shared.resolve("src"));
        Files.writeString(tempDir.resolve("tsconfig.json"), """
                {"files":[],"references":[{"path":"./apps/web"},{"path":"./libs/shared"}]}
                """);
        Files.writeString(shared.resolve("tsconfig.json"), compositeConfig());
        Files.writeString(app.resolve("tsconfig.json"), """
                {
                  "compilerOptions": {
                    "composite": true,
                    "target": "ES2022",
                    "module": "ESNext",
                    "moduleResolution": "Bundler",
                    "baseUrl": ".",
                    "disableSourceOfProjectReferenceRedirect": %s,
                    "paths": {"@shared/*":["../../libs/shared/dist/*"]}
                  },
                  "include": ["src/**/*.ts"],
                  "references": [{"path":"../../libs/shared"}]
                }
                """.formatted(disableRedirect));
        Path model = Files.writeString(shared.resolve("src/model.ts"),
                "export interface SharedModel { id: string; }\n");
        if (buildDeclaration) {
            Files.createDirectories(shared.resolve("dist"));
            Files.writeString(shared.resolve("dist/model.d.ts"),
                    "export interface SharedModel { id: string; }\n");
        }
        Path service = Files.writeString(app.resolve("src/service.ts"), """
                import { SharedModel } from '@shared/model';
                export class WebService { model!: SharedModel; }
                """);
        return new Fixture(List.of(
                candidate(service, "apps/web/src/service.ts"),
                candidate(model, "libs/shared/src/model.ts")
        ));
    }

    private static String compositeConfig() {
        return """
                {
                  "compilerOptions": {
                    "composite": true,
                    "declaration": true,
                    "rootDir": "src",
                    "outDir": "dist",
                    "target": "ES2022",
                    "module": "ESNext"
                  },
                  "include": ["src/**/*.ts"]
                }
                """;
    }

    private ParsedCodeProject parse(List<SourceFileCandidate> files) {
        DefaultTypeScriptCompilerApiRuntimeLocator locator = new DefaultTypeScriptCompilerApiRuntimeLocator();
        var runtime = locator.locate(tempDir);
        Assumptions.assumeTrue(runtime.isPresent(), "Este test requiere Node.js + módulo typescript resoluble.");
        SourceLanguageVersion version = SourceLanguageVersion.hinted(
                SourceLanguage.TYPESCRIPT, runtime.orElseThrow().compilerVersion());
        SourceRoot root = new SourceRoot("frontend", "Frontend", tempDir,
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

    private static com.marcosmoreira.domainmodelstudio.application.sourcecode.ParsedCodeType type(
            ParsedCodeProject project, String simpleName) {
        return project.types().stream().filter(value -> value.simpleName().equals(simpleName)).findFirst().orElseThrow();
    }

    private record Fixture(List<SourceFileCandidate> files) {
    }
}
