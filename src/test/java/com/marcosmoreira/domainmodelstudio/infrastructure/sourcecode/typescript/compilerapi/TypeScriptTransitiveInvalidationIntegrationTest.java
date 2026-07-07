package com.marcosmoreira.domainmodelstudio.infrastructure.sourcecode.typescript.compilerapi;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertFalse;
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
import java.security.MessageDigest;
import java.util.HexFormat;
import java.util.List;
import org.junit.jupiter.api.Assumptions;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.io.TempDir;

class TypeScriptTransitiveInvalidationIntegrationTest {
    private static final String OLD_A = "export function value(): number { return 1; }\n";
    private static final String STABLE_A = "export function value(): number { return 2; }\n";
    private static final String CHANGED_A = "export function value(): string { return '2'; }\n";
    private static final String B_SOURCE = "import { value } from './a'; export function doubled(): number { return Number(value()) * 2; }\n";
    private static final String C_SOURCE = "import { doubled } from './b'; export function result(): number { return doubled(); }\n";
    private static final String A_DTS = "export declare function value(): number;\n";
    private static final String B_DTS = "export declare function doubled(): number;\n";
    private static final String C_DTS = "export declare function result(): number;\n";

    @TempDir
    Path tempDir;

    @Test
    void implementationOnlyChangeWithStablePublicSignatureShouldNotInvalidateDependents() throws Exception {
        Fixture fixture = createFixture(STABLE_A);
        RuntimeFixture runtime = runtime();
        writeBuildInfo(fixture, runtime.version());

        ParsedCodeProject project = parse(fixture.files(), runtime, TypeScriptTransitiveInvalidationSettings.defaults());
        var service = type(project, "WebService");

        assertEquals("SIGNATURE_STABLE", service.metadata().get(ParsedCodeMetadataKeys.TYPESCRIPT_TRANSITIVE_INVALIDATION_MODE));
        assertEquals("2", service.metadata().get(ParsedCodeMetadataKeys.TYPESCRIPT_REFERENCED_MAP_EDGE_COUNT));
        assertEquals("0", service.metadata().get(ParsedCodeMetadataKeys.TYPESCRIPT_PUBLIC_SIGNATURE_CHANGED_COUNT));
        assertEquals("1", service.metadata().get(ParsedCodeMetadataKeys.TYPESCRIPT_PUBLIC_SIGNATURE_STABLE_COUNT));
        assertEquals("0", service.metadata().get(ParsedCodeMetadataKeys.TYPESCRIPT_AFFECTED_FILE_COUNT));
        assertEquals("0", service.metadata().get(ParsedCodeMetadataKeys.TYPESCRIPT_TRANSITIVELY_AFFECTED_FILE_COUNT));
        assertEquals("FRESH", service.metadata().get(ParsedCodeMetadataKeys.TYPESCRIPT_DECLARATION_FRESHNESS_MODE));
        assertEquals("0", service.metadata().get(ParsedCodeMetadataKeys.TYPESCRIPT_STALE_DECLARATION_COUNT));
        assertFalse(project.warnings().stream().anyMatch(value -> value.contains("potencialmente stale")));
    }

    @Test
    void publicApiChangeShouldInvalidateTransitiveDependentsFromReferencedMap() throws Exception {
        Fixture fixture = createFixture(CHANGED_A);
        RuntimeFixture runtime = runtime();
        writeBuildInfo(fixture, runtime.version());

        ParsedCodeProject project = parse(fixture.files(), runtime, TypeScriptTransitiveInvalidationSettings.defaults());
        var service = type(project, "WebService");

        assertEquals("TRANSITIVE", service.metadata().get(ParsedCodeMetadataKeys.TYPESCRIPT_TRANSITIVE_INVALIDATION_MODE));
        assertEquals("2", service.metadata().get(ParsedCodeMetadataKeys.TYPESCRIPT_REFERENCED_MAP_EDGE_COUNT));
        assertEquals("1", service.metadata().get(ParsedCodeMetadataKeys.TYPESCRIPT_PUBLIC_SIGNATURE_CHANGED_COUNT));
        assertEquals("3", service.metadata().get(ParsedCodeMetadataKeys.TYPESCRIPT_AFFECTED_FILE_COUNT));
        assertEquals("2", service.metadata().get(ParsedCodeMetadataKeys.TYPESCRIPT_TRANSITIVELY_AFFECTED_FILE_COUNT));
        assertEquals("2", service.metadata().get(ParsedCodeMetadataKeys.TYPESCRIPT_TRANSITIVE_STALE_DECLARATION_COUNT));
        assertEquals("3", service.metadata().get(ParsedCodeMetadataKeys.TYPESCRIPT_STALE_DECLARATION_COUNT));
        String affected = service.metadata().get(ParsedCodeMetadataKeys.TYPESCRIPT_AFFECTED_FILE_PATHS);
        assertTrue(affected.contains("/src/a.ts"));
        assertTrue(affected.contains("/src/b.ts"));
        assertTrue(affected.contains("/src/c.ts"));
        assertTrue(project.warnings().stream().anyMatch(value -> value.contains("potencialmente stale")));
    }

    @Test
    void affectedClosureShouldStopAtConfiguredLimitAndExposeTruncation() throws Exception {
        Fixture fixture = createFixture(CHANGED_A);
        RuntimeFixture runtime = runtime();
        writeBuildInfo(fixture, runtime.version());

        ParsedCodeProject project = parse(fixture.files(), runtime,
                new TypeScriptTransitiveInvalidationSettings(true, 2, 100));
        var service = type(project, "WebService");

        assertEquals("TRUNCATED", service.metadata().get(ParsedCodeMetadataKeys.TYPESCRIPT_TRANSITIVE_INVALIDATION_MODE));
        assertEquals("2", service.metadata().get(ParsedCodeMetadataKeys.TYPESCRIPT_AFFECTED_FILE_COUNT));
        assertEquals("1", service.metadata().get(ParsedCodeMetadataKeys.TYPESCRIPT_TRANSITIVELY_AFFECTED_FILE_COUNT));
        assertTrue(project.warnings().stream().anyMatch(value -> value.contains("límite conservador de 2 archivos")
                && value.contains("truncado")));
    }

    @Test
    void disabledTransitiveInvalidationShouldKeepDirectFreshnessBehaviorOnly() throws Exception {
        Fixture fixture = createFixture(CHANGED_A);
        RuntimeFixture runtime = runtime();
        writeBuildInfo(fixture, runtime.version());

        ParsedCodeProject project = parse(fixture.files(), runtime,
                new TypeScriptTransitiveInvalidationSettings(false, 50_000, 100));
        var service = type(project, "WebService");

        assertEquals("DISABLED", service.metadata().get(ParsedCodeMetadataKeys.TYPESCRIPT_TRANSITIVE_INVALIDATION_MODE));
        assertEquals("0", service.metadata().get(ParsedCodeMetadataKeys.TYPESCRIPT_AFFECTED_FILE_COUNT));
        assertEquals("0", service.metadata().get(ParsedCodeMetadataKeys.TYPESCRIPT_TRANSITIVELY_AFFECTED_FILE_COUNT));
        assertEquals("1", service.metadata().get(ParsedCodeMetadataKeys.TYPESCRIPT_STALE_DECLARATION_COUNT));
    }

    private Fixture createFixture(String currentA) throws Exception {
        Path app = tempDir.resolve("apps/web");
        Path core = tempDir.resolve("libs/core");
        Files.createDirectories(app.resolve("src"));
        Files.createDirectories(core.resolve("src"));
        Files.createDirectories(core.resolve("dist"));

        Files.writeString(tempDir.resolve("tsconfig.json"),
                "{\"files\":[],\"references\":[{\"path\":\"./apps/web\"},{\"path\":\"./libs/core\"}]}");
        Files.writeString(core.resolve("tsconfig.json"), """
                {
                  "compilerOptions": {
                    "composite": true,
                    "declaration": true,
                    "incremental": true,
                    "rootDir": "src",
                    "outDir": "dist",
                    "tsBuildInfoFile": "dist/core.tsbuildinfo",
                    "target": "ES2022",
                    "module": "ESNext",
                    "moduleResolution": "Bundler"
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
                    "paths": {"@core/*":["../../libs/core/dist/*"]}
                  },
                  "include": ["src/**/*.ts"],
                  "references": [{"path":"../../libs/core"}]
                }
                """);

        Path a = Files.writeString(core.resolve("src/a.ts"), currentA);
        Path b = Files.writeString(core.resolve("src/b.ts"), B_SOURCE);
        Path c = Files.writeString(core.resolve("src/c.ts"), C_SOURCE);
        Files.writeString(core.resolve("dist/a.d.ts"), A_DTS);
        Files.writeString(core.resolve("dist/b.d.ts"), B_DTS);
        Files.writeString(core.resolve("dist/c.d.ts"), C_DTS);
        Path buildInfo = core.resolve("dist/core.tsbuildinfo");
        Path service = Files.writeString(app.resolve("src/service.ts"),
                "import { result } from '@core/c'; export class WebService { read(): number { return result(); } }\n");
        return new Fixture(buildInfo, List.of(
                candidate(service, "apps/web/src/service.ts"),
                candidate(a, "libs/core/src/a.ts"),
                candidate(b, "libs/core/src/b.ts"),
                candidate(c, "libs/core/src/c.ts")
        ));
    }

    private void writeBuildInfo(Fixture fixture, String compilerVersion) throws Exception {
        Files.writeString(fixture.buildInfo(), """
                {
                  "fileNames":["../src/a.ts","../src/b.ts","../src/c.ts"],
                  "fileIdsList":[[1],[2]],
                  "fileInfos":[
                    {"version":"%s","signature":"%s"},
                    {"version":"%s","signature":"%s"},
                    {"version":"%s","signature":"%s"}
                  ],
                  "referencedMap":[[2,1],[3,2]],
                  "version":"%s"
                }
                """.formatted(
                sha256(OLD_A), sha256(A_DTS),
                sha256(B_SOURCE), sha256(B_DTS),
                sha256(C_SOURCE), sha256(C_DTS),
                compilerVersion));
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
            TypeScriptTransitiveInvalidationSettings transitiveSettings
    ) {
        SourceLanguageVersion version = SourceLanguageVersion.hinted(SourceLanguage.TYPESCRIPT, runtime.version());
        SourceRoot root = new SourceRoot("frontend", "Frontend", tempDir,
                SourceRootKind.FRONTEND, List.of(version));
        TypeScriptCompilerApiSourceCodeParserAdapter parser = new TypeScriptCompilerApiSourceCodeParserAdapter(
                runtime.locator(),
                TypeScriptCompilerApiExecutionPolicy.defaults(),
                TypeScriptDeclarationCoherenceSettings.defaults(),
                TypeScriptIncrementalBuildGraphSettings.defaults(),
                transitiveSettings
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

    private static String sha256(String value) throws Exception {
        return HexFormat.of().formatHex(MessageDigest.getInstance("SHA-256")
                .digest(value.getBytes(StandardCharsets.UTF_8)));
    }

    private record Fixture(Path buildInfo, List<SourceFileCandidate> files) {
    }

    private record RuntimeFixture(DefaultTypeScriptCompilerApiRuntimeLocator locator, String version) {
    }
}
