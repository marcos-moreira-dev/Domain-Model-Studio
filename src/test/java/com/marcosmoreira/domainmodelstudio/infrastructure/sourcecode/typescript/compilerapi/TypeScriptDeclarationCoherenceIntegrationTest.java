package com.marcosmoreira.domainmodelstudio.infrastructure.sourcecode.typescript.compilerapi;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertTrue;

import com.marcosmoreira.domainmodelstudio.application.sourcecode.ParsedCodeMetadataKeys;
import com.marcosmoreira.domainmodelstudio.application.sourcecode.ParsedCodeProject;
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
import java.nio.file.attribute.FileTime;
import java.time.Instant;
import java.util.List;
import org.junit.jupiter.api.Assumptions;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.io.TempDir;

class TypeScriptDeclarationCoherenceIntegrationTest {
    @TempDir
    Path tempDir;

    @Test
    void autoPolicyShouldRedirectStaleDeclarationToSource() throws Exception {
        Fixture fixture = createFixture();
        markStale(fixture.source(), fixture.declaration());

        ParsedCodeProject project = parse(fixture.files(), TypeScriptDeclarationCoherencePolicy.AUTO);
        var service = type(project, "WebService");

        assertEquals("AUTO", service.metadata().get(ParsedCodeMetadataKeys.TYPESCRIPT_DECLARATION_COHERENCE_POLICY));
        assertEquals("1", service.metadata().get(ParsedCodeMetadataKeys.TYPESCRIPT_STALE_DECLARATION_COUNT));
        assertEquals("1", service.metadata().get(ParsedCodeMetadataKeys.TYPESCRIPT_STALE_SOURCE_REDIRECT_COUNT));
        assertEquals("STALE_REDIRECTED", service.metadata().get(ParsedCodeMetadataKeys.TYPESCRIPT_DECLARATION_FRESHNESS_MODE));
        assertTrue(service.imports().stream().anyMatch(value -> value.alias().equals("SharedModel")
                && value.qualifiedName().equals("libs.shared.src.SharedModel")));
        assertTrue(project.warnings().stream().anyMatch(value -> value.contains("potencialmente stale")
                && value.contains("priorizó source")));
    }

    @Test
    void declarationFirstShouldKeepStaleOutputButExposeRisk() throws Exception {
        Fixture fixture = createFixture();
        markStale(fixture.source(), fixture.declaration());

        ParsedCodeProject project = parse(fixture.files(), TypeScriptDeclarationCoherencePolicy.DECLARATION_FIRST);
        var service = type(project, "WebService");

        assertEquals("DECLARATION_FIRST", service.metadata().get(ParsedCodeMetadataKeys.TYPESCRIPT_DECLARATION_COHERENCE_POLICY));
        assertEquals("1", service.metadata().get(ParsedCodeMetadataKeys.TYPESCRIPT_STALE_DECLARATION_COUNT));
        assertEquals("0", service.metadata().get(ParsedCodeMetadataKeys.TYPESCRIPT_STALE_SOURCE_REDIRECT_COUNT));
        assertEquals("STALE_ACCEPTED", service.metadata().get(ParsedCodeMetadataKeys.TYPESCRIPT_DECLARATION_FRESHNESS_MODE));
        assertTrue(project.warnings().stream().anyMatch(value -> value.contains("mantuvo declaration output")));
    }

    @Test
    void autoPolicyShouldKeepFreshDeclarationOutput() throws Exception {
        Fixture fixture = createFixture();
        markFresh(fixture.source(), fixture.declaration());

        ParsedCodeProject project = parse(fixture.files(), TypeScriptDeclarationCoherencePolicy.AUTO);
        var service = type(project, "WebService");

        assertEquals("FRESH", service.metadata().get(ParsedCodeMetadataKeys.TYPESCRIPT_DECLARATION_FRESHNESS_MODE));
        assertEquals("1", service.metadata().get(ParsedCodeMetadataKeys.TYPESCRIPT_FRESH_DECLARATION_COUNT));
        assertEquals("0", service.metadata().get(ParsedCodeMetadataKeys.TYPESCRIPT_STALE_DECLARATION_COUNT));
        assertEquals("0", service.metadata().get(ParsedCodeMetadataKeys.TYPESCRIPT_SOURCE_REDIRECT_COUNT));
        assertEquals("DECLARATION_OUTPUT", service.metadata().get(ParsedCodeMetadataKeys.TYPESCRIPT_REFERENCE_RESOLUTION_MODE));
    }

    @Test
    void sourceFirstShouldRedirectEvenFreshDeclaration() throws Exception {
        Fixture fixture = createFixture();
        markFresh(fixture.source(), fixture.declaration());

        ParsedCodeProject project = parse(fixture.files(), TypeScriptDeclarationCoherencePolicy.SOURCE_FIRST);
        var service = type(project, "WebService");

        assertEquals("SOURCE_FIRST", service.metadata().get(ParsedCodeMetadataKeys.TYPESCRIPT_DECLARATION_COHERENCE_POLICY));
        assertEquals("FRESH", service.metadata().get(ParsedCodeMetadataKeys.TYPESCRIPT_DECLARATION_FRESHNESS_MODE));
        assertEquals("1", service.metadata().get(ParsedCodeMetadataKeys.TYPESCRIPT_SOURCE_REDIRECT_COUNT));
        assertEquals("0", service.metadata().get(ParsedCodeMetadataKeys.TYPESCRIPT_STALE_SOURCE_REDIRECT_COUNT));
    }

    private Fixture createFixture() throws Exception {
        Path app = tempDir.resolve("apps/web");
        Path shared = tempDir.resolve("libs/shared");
        Files.createDirectories(app.resolve("src"));
        Files.createDirectories(shared.resolve("src"));
        Files.createDirectories(shared.resolve("dist"));

        Files.writeString(tempDir.resolve("tsconfig.json"), """
                {"files":[],"references":[{"path":"./apps/web"},{"path":"./libs/shared"}]}
                """);
        Files.writeString(shared.resolve("tsconfig.json"), """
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
                """);
        Files.writeString(app.resolve("tsconfig.json"), """
                {
                  "compilerOptions": {
                    "composite": true,
                    "target": "ES2022",
                    "module": "ESNext",
                    "moduleResolution": "Bundler",
                    "baseUrl": ".",
                    "paths": {"@shared/*":["../../libs/shared/dist/*"]}
                  },
                  "include": ["src/**/*.ts"],
                  "references": [{"path":"../../libs/shared"}]
                }
                """);

        Path source = Files.writeString(shared.resolve("src/model.ts"),
                "export interface SharedModel { id: string; sourceOnly?: number; }\n");
        Path declaration = Files.writeString(shared.resolve("dist/model.d.ts"),
                "export interface SharedModel { id: string; }\n");
        Path service = Files.writeString(app.resolve("src/service.ts"), """
                import { SharedModel } from '@shared/model';
                export class WebService { model!: SharedModel; }
                """);
        return new Fixture(source, declaration, List.of(
                candidate(service, "apps/web/src/service.ts"),
                candidate(source, "libs/shared/src/model.ts")
        ));
    }

    private void markStale(Path source, Path declaration) throws Exception {
        Instant base = Instant.now().minusSeconds(120);
        Files.setLastModifiedTime(declaration, FileTime.from(base));
        Files.setLastModifiedTime(source, FileTime.from(base.plusSeconds(20)));
    }

    private void markFresh(Path source, Path declaration) throws Exception {
        Instant base = Instant.now().minusSeconds(120);
        Files.setLastModifiedTime(source, FileTime.from(base));
        Files.setLastModifiedTime(declaration, FileTime.from(base.plusSeconds(20)));
    }

    private ParsedCodeProject parse(List<SourceFileCandidate> files, TypeScriptDeclarationCoherencePolicy policy) {
        DefaultTypeScriptCompilerApiRuntimeLocator locator = new DefaultTypeScriptCompilerApiRuntimeLocator();
        var runtime = locator.locate(tempDir);
        Assumptions.assumeTrue(runtime.isPresent(), "Este test requiere Node.js + módulo typescript resoluble.");
        SourceLanguageVersion version = SourceLanguageVersion.hinted(
                SourceLanguage.TYPESCRIPT, runtime.orElseThrow().compilerVersion());
        SourceRoot root = new SourceRoot("frontend", "Frontend", tempDir,
                SourceRootKind.FRONTEND, List.of(version));
        TypeScriptCompilerApiSourceCodeParserAdapter parser = new TypeScriptCompilerApiSourceCodeParserAdapter(
                locator,
                TypeScriptCompilerApiExecutionPolicy.defaults(),
                new TypeScriptDeclarationCoherenceSettings(policy, 0)
        );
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

    private record Fixture(Path source, Path declaration, List<SourceFileCandidate> files) {
    }
}
