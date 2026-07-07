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
import java.nio.charset.StandardCharsets;
import java.nio.file.Files;
import java.nio.file.Path;
import java.nio.file.attribute.FileTime;
import java.security.MessageDigest;
import java.time.Instant;
import java.util.HexFormat;
import java.util.List;
import org.junit.jupiter.api.Assumptions;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.io.TempDir;

class TypeScriptIncrementalBuildGraphIntegrationTest {
    @TempDir
    Path tempDir;

    @Test
    void changedSourceInBuildInfoShouldOverrideMisleadingFreshTimestamp() throws Exception {
        Fixture fixture = createFixture("export interface SharedModel { id: string; changed: number; }\n");
        RuntimeFixture runtime = runtime();
        writeBuildInfo(fixture, runtime.version(), sha256("export interface SharedModel { id: string; }\n"));
        markDeclarationNewerThanSource(fixture.source(), fixture.declaration());

        ParsedCodeProject project = parse(fixture.files(), runtime, TypeScriptIncrementalBuildGraphSettings.defaults());
        var service = type(project, "WebService");

        assertEquals("INCREMENTAL", service.metadata().get(ParsedCodeMetadataKeys.TYPESCRIPT_BUILD_GRAPH_MODE));
        assertEquals("1", service.metadata().get(ParsedCodeMetadataKeys.TYPESCRIPT_TSBUILDINFO_COUNT));
        assertEquals("1", service.metadata().get(ParsedCodeMetadataKeys.TYPESCRIPT_USABLE_TSBUILDINFO_COUNT));
        assertEquals("1", service.metadata().get(ParsedCodeMetadataKeys.TYPESCRIPT_CHANGED_BUILDINFO_SOURCE_COUNT));
        assertEquals("TSBUILDINFO", service.metadata().get(ParsedCodeMetadataKeys.TYPESCRIPT_FRESHNESS_EVIDENCE_MODE));
        assertEquals("STALE_REDIRECTED", service.metadata().get(ParsedCodeMetadataKeys.TYPESCRIPT_DECLARATION_FRESHNESS_MODE));
        assertEquals("1", service.metadata().get(ParsedCodeMetadataKeys.TYPESCRIPT_STALE_SOURCE_REDIRECT_COUNT));
    }

    @Test
    void currentSourceInBuildInfoShouldAvoidFalseTimestampStale() throws Exception {
        String current = "export interface SharedModel { id: string; current: number; }\n";
        Fixture fixture = createFixture(current);
        RuntimeFixture runtime = runtime();
        writeBuildInfo(fixture, runtime.version(), sha256(current));
        markSourceNewerThanDeclaration(fixture.source(), fixture.declaration());

        ParsedCodeProject project = parse(fixture.files(), runtime, TypeScriptIncrementalBuildGraphSettings.defaults());
        var service = type(project, "WebService");

        assertEquals("1", service.metadata().get(ParsedCodeMetadataKeys.TYPESCRIPT_CURRENT_BUILDINFO_SOURCE_COUNT));
        assertEquals("0", service.metadata().get(ParsedCodeMetadataKeys.TYPESCRIPT_CHANGED_BUILDINFO_SOURCE_COUNT));
        assertEquals("TSBUILDINFO", service.metadata().get(ParsedCodeMetadataKeys.TYPESCRIPT_FRESHNESS_EVIDENCE_MODE));
        assertEquals("FRESH", service.metadata().get(ParsedCodeMetadataKeys.TYPESCRIPT_DECLARATION_FRESHNESS_MODE));
        assertEquals("0", service.metadata().get(ParsedCodeMetadataKeys.TYPESCRIPT_SOURCE_REDIRECT_COUNT));
        assertEquals("DECLARATION_OUTPUT", service.metadata().get(ParsedCodeMetadataKeys.TYPESCRIPT_REFERENCE_RESOLUTION_MODE));
    }

    @Test
    void compilerVersionMismatchShouldFallBackToTimestampAndWarn() throws Exception {
        String current = "export interface SharedModel { id: string; current: number; }\n";
        Fixture fixture = createFixture(current);
        RuntimeFixture runtime = runtime();
        writeBuildInfo(fixture, "0.0.0", sha256(current));
        markSourceNewerThanDeclaration(fixture.source(), fixture.declaration());

        ParsedCodeProject project = parse(fixture.files(), runtime, TypeScriptIncrementalBuildGraphSettings.defaults());
        var service = type(project, "WebService");

        assertEquals("UNUSABLE", service.metadata().get(ParsedCodeMetadataKeys.TYPESCRIPT_BUILD_GRAPH_MODE));
        assertEquals("0", service.metadata().get(ParsedCodeMetadataKeys.TYPESCRIPT_USABLE_TSBUILDINFO_COUNT));
        assertEquals("TIMESTAMP", service.metadata().get(ParsedCodeMetadataKeys.TYPESCRIPT_FRESHNESS_EVIDENCE_MODE));
        assertEquals("STALE_REDIRECTED", service.metadata().get(ParsedCodeMetadataKeys.TYPESCRIPT_DECLARATION_FRESHNESS_MODE));
        assertTrue(project.warnings().stream().anyMatch(value -> value.contains("fue generado con TypeScript 0.0.0")
                && value.contains("evidencia fallback")));
    }

    @Test
    void disabledBuildGraphShouldUseTimestampWithoutPretendingIncrementalEvidence() throws Exception {
        String current = "export interface SharedModel { id: string; current: number; }\n";
        Fixture fixture = createFixture(current);
        RuntimeFixture runtime = runtime();
        writeBuildInfo(fixture, runtime.version(), sha256(current));
        markSourceNewerThanDeclaration(fixture.source(), fixture.declaration());

        ParsedCodeProject project = parse(fixture.files(), runtime,
                new TypeScriptIncrementalBuildGraphSettings(false, 16L * 1024 * 1024, true));
        var service = type(project, "WebService");

        assertEquals("DISABLED", service.metadata().get(ParsedCodeMetadataKeys.TYPESCRIPT_BUILD_GRAPH_MODE));
        assertEquals("TIMESTAMP", service.metadata().get(ParsedCodeMetadataKeys.TYPESCRIPT_FRESHNESS_EVIDENCE_MODE));
        assertEquals("STALE_REDIRECTED", service.metadata().get(ParsedCodeMetadataKeys.TYPESCRIPT_DECLARATION_FRESHNESS_MODE));
    }

    private Fixture createFixture(String sourceContent) throws Exception {
        Path app = tempDir.resolve("apps/web");
        Path shared = tempDir.resolve("libs/shared");
        Files.createDirectories(app.resolve("src"));
        Files.createDirectories(shared.resolve("src"));
        Files.createDirectories(shared.resolve("dist"));
        Files.writeString(tempDir.resolve("tsconfig.json"),
                "{\"files\":[],\"references\":[{\"path\":\"./apps/web\"},{\"path\":\"./libs/shared\"}]}");
        Files.writeString(shared.resolve("tsconfig.json"), """
                {
                  "compilerOptions": {
                    "composite": true,
                    "declaration": true,
                    "rootDir": "src",
                    "outDir": "dist",
                    "tsBuildInfoFile": "dist/shared.tsbuildinfo",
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
        Path source = Files.writeString(shared.resolve("src/model.ts"), sourceContent);
        Path declaration = Files.writeString(shared.resolve("dist/model.d.ts"),
                "export interface SharedModel { id: string; }\n");
        Path buildInfo = shared.resolve("dist/shared.tsbuildinfo");
        Path service = Files.writeString(app.resolve("src/service.ts"), """
                import { SharedModel } from '@shared/model';
                export class WebService { model!: SharedModel; }
                """);
        return new Fixture(source, declaration, buildInfo, List.of(
                candidate(service, "apps/web/src/service.ts"),
                candidate(source, "libs/shared/src/model.ts")
        ));
    }

    private void writeBuildInfo(Fixture fixture, String compilerVersion, String storedSourceHash) throws Exception {
        Files.writeString(fixture.buildInfo(), """
                {"fileNames":["../src/model.ts"],"fileInfos":[{"version":"%s"}],"version":"%s"}
                """.formatted(storedSourceHash, compilerVersion));
    }

    private void markDeclarationNewerThanSource(Path source, Path declaration) throws Exception {
        Instant base = Instant.now().minusSeconds(120);
        Files.setLastModifiedTime(source, FileTime.from(base));
        Files.setLastModifiedTime(declaration, FileTime.from(base.plusSeconds(20)));
    }

    private void markSourceNewerThanDeclaration(Path source, Path declaration) throws Exception {
        Instant base = Instant.now().minusSeconds(120);
        Files.setLastModifiedTime(declaration, FileTime.from(base));
        Files.setLastModifiedTime(source, FileTime.from(base.plusSeconds(20)));
    }

    private RuntimeFixture runtime() {
        DefaultTypeScriptCompilerApiRuntimeLocator locator = new DefaultTypeScriptCompilerApiRuntimeLocator();
        var runtime = locator.locate(tempDir);
        Assumptions.assumeTrue(runtime.isPresent(), "Este test requiere Node.js + módulo typescript resoluble.");
        return new RuntimeFixture(locator, runtime.orElseThrow().compilerVersion());
    }

    private ParsedCodeProject parse(
            List<SourceFileCandidate> files,
            RuntimeFixture runtime,
            TypeScriptIncrementalBuildGraphSettings buildGraph
    ) {
        SourceLanguageVersion version = SourceLanguageVersion.hinted(SourceLanguage.TYPESCRIPT, runtime.version());
        SourceRoot root = new SourceRoot("frontend", "Frontend", tempDir,
                SourceRootKind.FRONTEND, List.of(version));
        TypeScriptCompilerApiSourceCodeParserAdapter parser = new TypeScriptCompilerApiSourceCodeParserAdapter(
                runtime.locator(),
                TypeScriptCompilerApiExecutionPolicy.defaults(),
                new TypeScriptDeclarationCoherenceSettings(TypeScriptDeclarationCoherencePolicy.AUTO, 0),
                buildGraph
        );
        var capability = parser.capabilityFor(new SourceCodeParserCapabilityRequest(
                SourceLanguage.TYPESCRIPT, version, root, null));
        return parser.parse(new SourceCodeParseRequest(
                root, version, files, SourceCodeImportProgressListener.NONE, null, capability));
    }

    private static String sha256(String text) throws Exception {
        byte[] digest = MessageDigest.getInstance("SHA-256").digest(text.getBytes(StandardCharsets.UTF_8));
        return HexFormat.of().formatHex(digest);
    }

    private static SourceFileCandidate candidate(Path absolutePath, String relativePath) {
        return new SourceFileCandidate(absolutePath, Path.of(relativePath), SourceLanguage.TYPESCRIPT, "frontend");
    }

    private static com.marcosmoreira.domainmodelstudio.application.sourcecode.ParsedCodeType type(
            ParsedCodeProject project, String simpleName) {
        return project.types().stream().filter(value -> value.simpleName().equals(simpleName)).findFirst().orElseThrow();
    }

    private record Fixture(Path source, Path declaration, Path buildInfo, List<SourceFileCandidate> files) {
    }

    private record RuntimeFixture(DefaultTypeScriptCompilerApiRuntimeLocator locator, String version) {
    }
}
