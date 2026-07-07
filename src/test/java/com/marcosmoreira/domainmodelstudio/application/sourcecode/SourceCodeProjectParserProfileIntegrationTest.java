package com.marcosmoreira.domainmodelstudio.application.sourcecode;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertFalse;
import static org.junit.jupiter.api.Assertions.assertTrue;

import com.marcosmoreira.domainmodelstudio.application.sourcecode.capability.SourceCodeParserBackendDescriptor;
import com.marcosmoreira.domainmodelstudio.application.sourcecode.capability.SourceCodeParserCapability;
import com.marcosmoreira.domainmodelstudio.application.sourcecode.capability.SourceCodeParserCapabilityLevel;
import com.marcosmoreira.domainmodelstudio.application.sourcecode.compatibility.CompatibilityEvidence;
import com.marcosmoreira.domainmodelstudio.application.sourcecode.compatibility.CompatibilityEvidenceKind;
import com.marcosmoreira.domainmodelstudio.application.sourcecode.compatibility.CompatibilityProfileMode;
import com.marcosmoreira.domainmodelstudio.application.sourcecode.compatibility.DetectSourceCompatibilityProfilesUseCase;
import com.marcosmoreira.domainmodelstudio.application.sourcecode.compatibility.SourceCompatibilityDetectionResult;
import com.marcosmoreira.domainmodelstudio.application.sourcecode.compatibility.SourceCompatibilityProfile;
import com.marcosmoreira.domainmodelstudio.application.sourcecode.compatibility.SourceCompatibilityTechnologies;
import com.marcosmoreira.domainmodelstudio.application.sourcecode.compatibility.VersionedTechnologySelection;
import com.marcosmoreira.domainmodelstudio.infrastructure.sourcecode.FileSystemSourceDirectoryScanner;
import com.marcosmoreira.domainmodelstudio.infrastructure.sourcecode.FileSystemSourceRootDetector;
import com.marcosmoreira.domainmodelstudio.infrastructure.sourcecode.compatibility.FileSystemSourceCompatibilityProfileDetector;
import com.marcosmoreira.domainmodelstudio.infrastructure.sourcecode.typescript.TypeScriptSourceCodeParserAdapter;
import java.nio.file.Files;
import java.nio.file.Path;
import java.util.List;
import java.util.concurrent.atomic.AtomicReference;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.io.TempDir;

class SourceCodeProjectParserProfileIntegrationTest {

    @TempDir
    Path tempDir;

    @Test
    void detectedTypeScriptVersionShouldDriveRealBackendSelectionAndRemainTraceable() throws Exception {
        Files.writeString(tempDir.resolve("package.json"), """
                { "devDependencies": { "typescript": "5.4.5" } }
                """);
        Files.writeString(tempDir.resolve("tsconfig.json"), "{}");
        Files.writeString(tempDir.resolve("pedido.ts"), "export class Pedido { id!: string; }\n");

        FileSystemSourceRootDetector roots = new FileSystemSourceRootDetector();
        SourceCodeProjectParserUseCase useCase = new SourceCodeProjectParserUseCase(
                new FileSystemSourceDirectoryScanner(roots),
                new SourceCodeParserRegistry(List.of(new TypeScriptSourceCodeParserAdapter())),
                new ParsedCodeProjectNormalizer(),
                new DetectSourceCompatibilityProfilesUseCase(
                        roots,
                        new FileSystemSourceCompatibilityProfileDetector())
        );

        SourceCodeParseOutcome outcome = useCase.parseDetailed(SourceCodeImportRequest.flexible(tempDir));

        assertEquals(1, outcome.compatibilityProfiles().size());
        assertEquals("5.4.5", outcome.compatibilityProfiles().getFirst()
                .effectiveVersion("typescript").orElseThrow());
        assertEquals(1, outcome.parserExecutions().size());
        SourceCodeParserExecutionTrace trace = outcome.parserExecutions().getFirst();
        assertEquals("5.4.5", trace.requestedVersion());
        assertEquals("5.4.5", trace.profileEffectiveVersion());
        assertEquals(SourceCodeParserExecutionStatus.EXECUTED, trace.status());
        assertEquals(SourceCodeParserCapabilityLevel.PARTIAL, trace.capabilityLevel());
        assertEquals("typescript-lexical-semantic", trace.backendId());
        assertTrue(trace.evidence().stream().anyMatch(evidence -> evidence.observedValue().contains("5.4.5")));
        assertTrue(outcome.project().types().stream().anyMatch(type -> type.simpleName().equals("Pedido")));
        assertTrue(outcome.hasDegradedExecutions(), "El backend TypeScript heurístico debe quedar trazado como parcial.");
    }

    @Test
    void preferredVersionOverrideShouldWinOverDetectionInParserRequestAndTrace() throws Exception {
        Files.writeString(tempDir.resolve("package.json"), """
                { "devDependencies": { "typescript": "5.4.5" } }
                """);
        Files.writeString(tempDir.resolve("tsconfig.json"), "{}");
        Files.writeString(tempDir.resolve("pedido.ts"), "export class Pedido {}\n");

        FileSystemSourceRootDetector roots = new FileSystemSourceRootDetector();
        SourceCodeProjectParserUseCase useCase = new SourceCodeProjectParserUseCase(
                new FileSystemSourceDirectoryScanner(roots),
                new SourceCodeParserRegistry(List.of(new TypeScriptSourceCodeParserAdapter())),
                new ParsedCodeProjectNormalizer(),
                new DetectSourceCompatibilityProfilesUseCase(
                        roots,
                        new FileSystemSourceCompatibilityProfileDetector())
        );
        SourceCodeImportRequest request = new SourceCodeImportRequest(
                tempDir,
                List.of(SourceLanguageVersion.hinted(SourceLanguage.TYPESCRIPT, "5.6.2")),
                false
        );

        SourceCodeParseOutcome outcome = useCase.parseDetailed(request);

        assertEquals(CompatibilityProfileMode.AUTO_WITH_OVERRIDES,
                outcome.compatibilityProfiles().getFirst().mode());
        assertEquals("5.4.5", outcome.compatibilityProfiles().getFirst()
                .selection("typescript").orElseThrow().detectedVersion());
        assertEquals("5.6.2", outcome.parserExecutions().getFirst().requestedVersion());
        assertEquals("5.6.2", outcome.parserExecutions().getFirst().profileEffectiveVersion());
        assertTrue(outcome.parserExecutions().getFirst().evidence().stream()
                .anyMatch(evidence -> evidence.kind() == CompatibilityEvidenceKind.USER_OVERRIDE));
    }

    @Test
    void selectedParserShouldReceiveEffectiveProfileAndCapabilityContext() throws Exception {
        Path file = Files.writeString(tempDir.resolve("sample.ts"), "export class Sample {}\n");
        SourceLanguageVersion rootVersion = SourceLanguageVersion.flexible(SourceLanguage.TYPESCRIPT);
        SourceRoot root = new SourceRoot("frontend", "Frontend", tempDir, SourceRootKind.FRONTEND,
                List.of(rootVersion));
        SourceScanResult scan = new SourceScanResult(
                List.of(root),
                List.of(new SourceFileCandidate(file, Path.of("sample.ts"), SourceLanguage.TYPESCRIPT, root.id())),
                List.of(), List.of());

        CompatibilityEvidence evidence = CompatibilityEvidence.file(
                CompatibilityEvidenceKind.BUILD_DESCRIPTOR,
                "package.json",
                "devDependencies.typescript",
                "5.5.4",
                ParsedCodeConfidence.HIGH
        );
        SourceCompatibilityProfile profile = new SourceCompatibilityProfile(
                "profile-frontend",
                "frontend",
                root.id(),
                CompatibilityProfileMode.AUTO,
                List.of(VersionedTechnologySelection.detected(
                        SourceCompatibilityTechnologies.TYPESCRIPT,
                        "5.5.4",
                        ParsedCodeConfidence.HIGH,
                        List.of(evidence)))
        );

        AtomicReference<SourceCodeParseRequest> captured = new AtomicReference<>();
        SourceCodeParserPort spy = capturingParser(captured);
        DetectSourceCompatibilityProfilesUseCase detector = new DetectSourceCompatibilityProfilesUseCase(
                ignored -> new SourceRootDetectionResult(tempDir, List.of(root), List.of()),
                ignored -> new SourceCompatibilityDetectionResult(tempDir, List.of(profile), List.of())
        );
        SourceCodeProjectParserUseCase useCase = new SourceCodeProjectParserUseCase(
                ignored -> scan,
                new SourceCodeParserRegistry(List.of(spy)),
                new ParsedCodeProjectNormalizer(),
                detector
        );

        SourceCodeParseOutcome outcome = useCase.parseDetailed(SourceCodeImportRequest.flexible(tempDir));

        SourceCodeParseRequest parserRequest = captured.get();
        assertTrue(parserRequest != null, "El parser espía debe haber sido invocado.");
        assertEquals("5.5.4", parserRequest.languageVersion().versionHint());
        assertEquals("profile-frontend", parserRequest.compatibilityProfileOptional().orElseThrow().id());
        assertEquals(SourceCodeParserCapabilityLevel.FULL,
                parserRequest.parserCapabilityOptional().orElseThrow().level());
        assertEquals("profile-frontend", outcome.parserExecutions().getFirst().profileId());
    }

    @Test
    void compatibilityDetectionFailureShouldFallbackToRootVersionWithoutBlockingParsing() throws Exception {
        Path file = Files.writeString(tempDir.resolve("sample.ts"), "export class Sample {}\n");
        SourceLanguageVersion rootVersion = SourceLanguageVersion.hinted(SourceLanguage.TYPESCRIPT, "5.2.2");
        SourceRoot root = new SourceRoot("frontend", "Frontend", tempDir, SourceRootKind.FRONTEND,
                List.of(rootVersion));
        SourceScanResult scan = new SourceScanResult(
                List.of(root),
                List.of(new SourceFileCandidate(file, Path.of("sample.ts"), SourceLanguage.TYPESCRIPT, root.id())),
                List.of(), List.of());
        AtomicReference<SourceCodeParseRequest> captured = new AtomicReference<>();
        DetectSourceCompatibilityProfilesUseCase brokenDetector = new DetectSourceCompatibilityProfilesUseCase(
                ignored -> new SourceRootDetectionResult(tempDir, List.of(root), List.of()),
                ignored -> { throw new IllegalStateException("descriptor corrupto"); }
        );
        SourceCodeProjectParserUseCase useCase = new SourceCodeProjectParserUseCase(
                ignored -> scan,
                new SourceCodeParserRegistry(List.of(capturingParser(captured))),
                new ParsedCodeProjectNormalizer(),
                brokenDetector
        );

        SourceCodeParseOutcome outcome = useCase.parseDetailed(SourceCodeImportRequest.flexible(tempDir));

        assertEquals("5.2.2", captured.get().languageVersion().versionHint());
        assertTrue(captured.get().compatibilityProfileOptional().isEmpty());
        assertTrue(outcome.compatibilityWarnings().stream()
                .anyMatch(warning -> warning.contains("se continuará con las versiones de las raíces fuente")));
        assertTrue(outcome.project().warnings().stream()
                .anyMatch(warning -> warning.contains("descriptor corrupto")));
    }

    @Test
    void legacyConstructorShouldKeepRootVersionBehaviorWithoutInventingProfiles() throws Exception {
        Path file = Files.writeString(tempDir.resolve("sample.ts"), "export class Sample {}\n");
        SourceLanguageVersion version = SourceLanguageVersion.hinted(SourceLanguage.TYPESCRIPT, "5.3.3");
        SourceRoot root = new SourceRoot("frontend", "Frontend", tempDir, SourceRootKind.FRONTEND, List.of(version));
        SourceScanResult scan = new SourceScanResult(
                List.of(root),
                List.of(new SourceFileCandidate(file, Path.of("sample.ts"), SourceLanguage.TYPESCRIPT, root.id())),
                List.of(), List.of());
        AtomicReference<SourceCodeParseRequest> captured = new AtomicReference<>();
        SourceCodeProjectParserUseCase useCase = new SourceCodeProjectParserUseCase(
                ignored -> scan,
                new SourceCodeParserRegistry(List.of(capturingParser(captured))),
                new ParsedCodeProjectNormalizer()
        );

        SourceCodeParseOutcome outcome = useCase.parseDetailed(SourceCodeImportRequest.flexible(tempDir));

        assertTrue(outcome.compatibilityProfiles().isEmpty());
        assertEquals("5.3.3", captured.get().languageVersion().versionHint());
        assertTrue(captured.get().compatibilityProfileOptional().isEmpty());
        assertEquals("", outcome.parserExecutions().getFirst().profileId());
    }

    @Test
    void strictUnknownBackendShouldBeRejectedAndTracedInsteadOfSilentlySkipped() throws Exception {
        Path file = Files.writeString(tempDir.resolve("future.ts"), "export class Future {}\n");
        SourceLanguageVersion version = new SourceLanguageVersion(SourceLanguage.TYPESCRIPT, "7.0", true);
        SourceRoot root = new SourceRoot("frontend", "Frontend", tempDir, SourceRootKind.FRONTEND, List.of(version));
        SourceScanResult scan = new SourceScanResult(
                List.of(root),
                List.of(new SourceFileCandidate(file, Path.of("future.ts"), SourceLanguage.TYPESCRIPT, root.id())),
                List.of(), List.of());
        SourceCodeProjectParserUseCase useCase = new SourceCodeProjectParserUseCase(
                ignored -> scan,
                new SourceCodeParserRegistry(List.of(new TypeScriptSourceCodeParserAdapter())),
                new ParsedCodeProjectNormalizer()
        );

        SourceCodeParseOutcome outcome = useCase.parseDetailed(SourceCodeImportRequest.flexible(tempDir));

        assertTrue(outcome.project().types().isEmpty());
        assertEquals(1, outcome.parserExecutions().size());
        assertEquals(SourceCodeParserExecutionStatus.REJECTED, outcome.parserExecutions().getFirst().status());
        assertEquals(SourceCodeParserCapabilityLevel.UNKNOWN, outcome.parserExecutions().getFirst().capabilityLevel());
        assertTrue(outcome.hasDegradedExecutions());
        assertFalse(outcome.parserExecutions().getFirst().findings().isEmpty());
    }

    private static SourceCodeParserPort capturingParser(AtomicReference<SourceCodeParseRequest> captured) {
        return new SourceCodeParserPort() {
            private final SourceCodeParserBackendDescriptor backend = new SourceCodeParserBackendDescriptor(
                    "spy-ts", "Spy TypeScript", "1", "test", SourceLanguage.TYPESCRIPT);

            @Override
            public boolean supports(SourceLanguage language, SourceLanguageVersion version) {
                return language == SourceLanguage.TYPESCRIPT;
            }

            @Override
            public SourceCodeParserBackendDescriptor backendDescriptor() {
                return backend;
            }

            @Override
            public SourceCodeParserCapability capabilityFor(SourceLanguage language, SourceLanguageVersion version) {
                if (language != SourceLanguage.TYPESCRIPT) {
                    return new SourceCodeParserCapability(backend, version,
                            SourceCodeParserCapabilityLevel.UNSUPPORTED, "", false, List.of());
                }
                return new SourceCodeParserCapability(
                        backend,
                        version,
                        SourceCodeParserCapabilityLevel.FULL,
                        version.versionHint(),
                        true,
                        List.of("capability-spy")
                );
            }

            @Override
            public ParsedCodeProject parse(SourceCodeParseRequest request) {
                captured.set(request);
                return new ParsedCodeProject("spy", List.of(), List.of(), List.of(), List.of(), List.of());
            }
        };
    }
}
