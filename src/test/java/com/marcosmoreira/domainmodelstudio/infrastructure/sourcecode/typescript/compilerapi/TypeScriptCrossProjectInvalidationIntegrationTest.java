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
import java.security.MessageDigest;
import java.util.HexFormat;
import java.util.List;
import org.junit.jupiter.api.Assumptions;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.io.TempDir;

class TypeScriptCrossProjectInvalidationIntegrationTest {
    private static final String OLD_CORE = "export function value(): number { return 1; }\n";
    private static final String STABLE_CORE = "export function value(): number { return 2; }\n";
    private static final String CHANGED_CORE = "export function value(): string { return '2'; }\n";
    private static final String CORE_DTS = "export declare function value(): number;\n";
    private static final String SERVICE_SOURCE = "import { value } from '@core/a'; export function read(): number { return Number(value()); }\n";
    private static final String SERVICE_DTS = "export declare function read(): number;\n";
    private static final String SCREEN_SOURCE = "import { read } from '@app/service'; export class Screen { render(): number { return read(); } }\n";
    private static final String SCREEN_DTS = "export declare class Screen { render(): number; }\n";

    @TempDir
    Path tempDir;

    @Test
    void publicApiChangeShouldCrossTwoProjectReferenceBoundariesThroughDeclarationOutputs() throws Exception {
        Fixture fixture = createFixture(CHANGED_CORE);
        RuntimeFixture runtime = runtime();
        writeBuildInfo(fixture, runtime.version());

        ParsedCodeProject project = parse(fixture.files(), runtime);
        var screen = type(project, "Screen");
        assertEquals("TRANSITIVE", screen.metadata().get(ParsedCodeMetadataKeys.TYPESCRIPT_TRANSITIVE_INVALIDATION_MODE));
        assertEquals("TRANSITIVE", screen.metadata().get(ParsedCodeMetadataKeys.TYPESCRIPT_CROSS_PROJECT_INVALIDATION_MODE));
        assertEquals("2", screen.metadata().get(ParsedCodeMetadataKeys.TYPESCRIPT_SOURCE_DECLARATION_BRIDGE_COUNT));
        assertEquals("2", screen.metadata().get(ParsedCodeMetadataKeys.TYPESCRIPT_CROSS_PROJECT_AFFECTED_FILE_COUNT));
        assertEquals("3", screen.metadata().get(ParsedCodeMetadataKeys.TYPESCRIPT_AFFECTED_FILE_COUNT));
        assertEquals("2", screen.metadata().get(ParsedCodeMetadataKeys.TYPESCRIPT_REFERENCED_MAP_EDGE_COUNT));

        String crossProjectPaths = screen.metadata().get(ParsedCodeMetadataKeys.TYPESCRIPT_CROSS_PROJECT_AFFECTED_FILE_PATHS);
        assertTrue(crossProjectPaths.contains("/apps/web/src/service.ts"));
        assertTrue(crossProjectPaths.contains("/apps/shell/src/screen.ts"));
    }

    @Test
    void implementationOnlyChangeShouldNotCrossProjectBoundaryWhenPublicSignatureIsStable() throws Exception {
        Fixture fixture = createFixture(STABLE_CORE);
        RuntimeFixture runtime = runtime();
        writeBuildInfo(fixture, runtime.version());

        ParsedCodeProject project = parse(fixture.files(), runtime);
        var screen = type(project, "Screen");

        assertEquals("SIGNATURE_STABLE", screen.metadata().get(ParsedCodeMetadataKeys.TYPESCRIPT_TRANSITIVE_INVALIDATION_MODE));
        assertEquals("NONE", screen.metadata().get(ParsedCodeMetadataKeys.TYPESCRIPT_CROSS_PROJECT_INVALIDATION_MODE));
        assertEquals("2", screen.metadata().get(ParsedCodeMetadataKeys.TYPESCRIPT_SOURCE_DECLARATION_BRIDGE_COUNT));
        assertEquals("0", screen.metadata().get(ParsedCodeMetadataKeys.TYPESCRIPT_CROSS_PROJECT_AFFECTED_FILE_COUNT));
        assertEquals("0", screen.metadata().get(ParsedCodeMetadataKeys.TYPESCRIPT_AFFECTED_FILE_COUNT));
    }

    private Fixture createFixture(String currentCore) throws Exception {
        Path core = tempDir.resolve("libs/core");
        Path app = tempDir.resolve("apps/web");
        Path shell = tempDir.resolve("apps/shell");
        Files.createDirectories(core.resolve("src"));
        Files.createDirectories(core.resolve("dist"));
        Files.createDirectories(app.resolve("src"));
        Files.createDirectories(app.resolve("dist"));
        Files.createDirectories(shell.resolve("src"));
        Files.createDirectories(shell.resolve("dist"));

        Files.writeString(tempDir.resolve("tsconfig.json"),
                "{\"files\":[],\"references\":[{\"path\":\"./libs/core\"},{\"path\":\"./apps/web\"},{\"path\":\"./apps/shell\"}]}");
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
                    "declaration": true,
                    "incremental": true,
                    "rootDir": "src",
                    "outDir": "dist",
                    "tsBuildInfoFile": "dist/app.tsbuildinfo",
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
        Files.writeString(shell.resolve("tsconfig.json"), """
                {
                  "compilerOptions": {
                    "composite": true,
                    "declaration": true,
                    "incremental": true,
                    "rootDir": "src",
                    "outDir": "dist",
                    "tsBuildInfoFile": "dist/shell.tsbuildinfo",
                    "target": "ES2022",
                    "module": "ESNext",
                    "moduleResolution": "Bundler",
                    "baseUrl": ".",
                    "paths": {"@app/*":["../web/dist/*"]}
                  },
                  "include": ["src/**/*.ts"],
                  "references": [{"path":"../web"}]
                }
                """);

        Path coreSource = Files.writeString(core.resolve("src/a.ts"), currentCore);
        Files.writeString(core.resolve("dist/a.d.ts"), CORE_DTS);
        Path service = Files.writeString(app.resolve("src/service.ts"), SERVICE_SOURCE);
        Files.writeString(app.resolve("dist/service.d.ts"), SERVICE_DTS);
        Path screen = Files.writeString(shell.resolve("src/screen.ts"), SCREEN_SOURCE);
        Files.writeString(shell.resolve("dist/screen.d.ts"), SCREEN_DTS);

        return new Fixture(
                core.resolve("dist/core.tsbuildinfo"),
                app.resolve("dist/app.tsbuildinfo"),
                shell.resolve("dist/shell.tsbuildinfo"),
                List.of(
                        candidate(coreSource, "libs/core/src/a.ts"),
                        candidate(service, "apps/web/src/service.ts"),
                        candidate(screen, "apps/shell/src/screen.ts")
                ));
    }

    private void writeBuildInfo(Fixture fixture, String compilerVersion) throws Exception {
        Files.writeString(fixture.coreBuildInfo(), """
                {
                  "fileNames":["../src/a.ts"],
                  "fileInfos":[{"version":"%s","signature":"%s"}],
                  "version":"%s"
                }
                """.formatted(sha256(OLD_CORE), sha256(CORE_DTS), compilerVersion));

        Files.writeString(fixture.appBuildInfo(), """
                {
                  "fileNames":["../../../libs/core/dist/a.d.ts","../src/service.ts"],
                  "fileIdsList":[[1]],
                  "fileInfos":[
                    {"version":"%s"},
                    {"version":"%s","signature":"%s"}
                  ],
                  "referencedMap":[[2,1]],
                  "version":"%s"
                }
                """.formatted(sha256(CORE_DTS), sha256(SERVICE_SOURCE), sha256(SERVICE_DTS), compilerVersion));

        Files.writeString(fixture.shellBuildInfo(), """
                {
                  "fileNames":["../../web/dist/service.d.ts","../src/screen.ts"],
                  "fileIdsList":[[1]],
                  "fileInfos":[
                    {"version":"%s"},
                    {"version":"%s","signature":"%s"}
                  ],
                  "referencedMap":[[2,1]],
                  "version":"%s"
                }
                """.formatted(sha256(SERVICE_DTS), sha256(SCREEN_SOURCE), sha256(SCREEN_DTS), compilerVersion));
    }

    private RuntimeFixture runtime() {
        DefaultTypeScriptCompilerApiRuntimeLocator locator = new DefaultTypeScriptCompilerApiRuntimeLocator();
        var runtime = locator.locate(tempDir);
        Assumptions.assumeTrue(runtime.isPresent(), "Este test requiere Node.js + módulo typescript resoluble.");
        return new RuntimeFixture(locator, runtime.orElseThrow().compilerVersion());
    }

    private ParsedCodeProject parse(List<SourceFileCandidate> files, RuntimeFixture runtime) {
        SourceLanguageVersion version = SourceLanguageVersion.hinted(SourceLanguage.TYPESCRIPT, runtime.version());
        SourceRoot root = new SourceRoot("frontend", "Frontend", tempDir,
                SourceRootKind.FRONTEND, List.of(version));
        TypeScriptCompilerApiSourceCodeParserAdapter parser = new TypeScriptCompilerApiSourceCodeParserAdapter(
                runtime.locator(),
                TypeScriptCompilerApiExecutionPolicy.defaults(),
                TypeScriptDeclarationCoherenceSettings.defaults(),
                TypeScriptIncrementalBuildGraphSettings.defaults(),
                TypeScriptTransitiveInvalidationSettings.defaults()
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

    private record Fixture(
            Path coreBuildInfo,
            Path appBuildInfo,
            Path shellBuildInfo,
            List<SourceFileCandidate> files
    ) {
    }

    private record RuntimeFixture(DefaultTypeScriptCompilerApiRuntimeLocator locator, String version) {
    }
}
