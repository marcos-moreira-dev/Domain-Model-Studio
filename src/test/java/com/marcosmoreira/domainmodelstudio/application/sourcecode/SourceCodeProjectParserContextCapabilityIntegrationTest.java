package com.marcosmoreira.domainmodelstudio.application.sourcecode;

import static org.junit.jupiter.api.Assertions.assertEquals;

import com.marcosmoreira.domainmodelstudio.application.sourcecode.capability.SourceCodeParserBackendDescriptor;
import com.marcosmoreira.domainmodelstudio.application.sourcecode.capability.SourceCodeParserCapability;
import com.marcosmoreira.domainmodelstudio.application.sourcecode.capability.SourceCodeParserCapabilityLevel;
import com.marcosmoreira.domainmodelstudio.application.sourcecode.capability.SourceCodeParserCapabilityRequest;
import java.nio.file.Files;
import java.nio.file.Path;
import java.util.List;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.io.TempDir;

class SourceCodeProjectParserContextCapabilityIntegrationTest {
    @TempDir
    Path tempDir;

    @Test
    void realPipelineShouldEvaluateBackendWithCurrentSourceRootContext() throws Exception {
        Path file = Files.writeString(tempDir.resolve("sample.ts"), "export class Sample {}\n");
        SourceLanguageVersion version = SourceLanguageVersion.hinted(SourceLanguage.TYPESCRIPT, "5.8.3");
        SourceRoot root = new SourceRoot("frontend", "Frontend", tempDir,
                SourceRootKind.FRONTEND, List.of(version));
        SourceScanResult scan = new SourceScanResult(
                List.of(root),
                List.of(new SourceFileCandidate(file, Path.of("sample.ts"), SourceLanguage.TYPESCRIPT, root.id())),
                List.of(), List.of());
        SourceCodeProjectParserUseCase useCase = new SourceCodeProjectParserUseCase(
                ignored -> scan,
                new SourceCodeParserRegistry(List.of(contextRequiredParser())),
                new ParsedCodeProjectNormalizer()
        );

        SourceCodeParseOutcome outcome = useCase.parseDetailed(SourceCodeImportRequest.flexible(tempDir));

        assertEquals(SourceCodeParserCapabilityLevel.FULL,
                outcome.parserExecutions().getFirst().capabilityLevel());
        assertEquals("context-required", outcome.parserExecutions().getFirst().backendId());
    }

    private SourceCodeParserPort contextRequiredParser() {
        return new SourceCodeParserPort() {
            private final SourceCodeParserBackendDescriptor backend = new SourceCodeParserBackendDescriptor(
                    "context-required", "Context required", "1", "test", SourceLanguage.TYPESCRIPT);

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
                return new SourceCodeParserCapability(backend, version,
                        SourceCodeParserCapabilityLevel.UNSUPPORTED, "", false,
                        List.of("Sin raíz no se puede localizar la toolchain."));
            }

            @Override
            public SourceCodeParserCapability capabilityFor(SourceCodeParserCapabilityRequest request) {
                return new SourceCodeParserCapability(backend, request.version(),
                        request.sourceRootOptional().isPresent()
                                ? SourceCodeParserCapabilityLevel.FULL
                                : SourceCodeParserCapabilityLevel.UNSUPPORTED,
                        request.version().versionHint(), request.sourceRootOptional().isPresent(), List.of());
            }

            @Override
            public ParsedCodeProject parse(SourceCodeParseRequest request) {
                return new ParsedCodeProject("test", List.of(), List.of(), List.of(), List.of(), List.of());
            }
        };
    }
}
