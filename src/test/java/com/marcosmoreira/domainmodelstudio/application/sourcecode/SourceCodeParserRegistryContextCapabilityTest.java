package com.marcosmoreira.domainmodelstudio.application.sourcecode;

import static org.junit.jupiter.api.Assertions.assertEquals;

import com.marcosmoreira.domainmodelstudio.application.sourcecode.capability.SourceCodeParserBackendDescriptor;
import com.marcosmoreira.domainmodelstudio.application.sourcecode.capability.SourceCodeParserCapability;
import com.marcosmoreira.domainmodelstudio.application.sourcecode.capability.SourceCodeParserCapabilityLevel;
import com.marcosmoreira.domainmodelstudio.application.sourcecode.capability.SourceCodeParserCapabilityRequest;
import java.nio.file.Path;
import java.util.List;
import org.junit.jupiter.api.Test;

class SourceCodeParserRegistryContextCapabilityTest {

    @Test
    void registryShouldPassSourceRootContextToBackendCapabilityEvaluation() {
        SourceLanguageVersion version = SourceLanguageVersion.hinted(SourceLanguage.TYPESCRIPT, "5.8.3");
        SourceRoot root = new SourceRoot("frontend", "Frontend", Path.of("frontend"),
                SourceRootKind.FRONTEND, List.of(version));
        SourceCodeParserRegistry registry = new SourceCodeParserRegistry(List.of(contextAwareParser()));

        var selection = registry.selectionFor(new SourceCodeParserCapabilityRequest(
                SourceLanguage.TYPESCRIPT, version, root, null)).orElseThrow();

        assertEquals(SourceCodeParserCapabilityLevel.FULL, selection.capability().level());
        assertEquals("context-aware", selection.capability().backend().id());
    }

    private SourceCodeParserPort contextAwareParser() {
        return new SourceCodeParserPort() {
            private final SourceCodeParserBackendDescriptor backend = new SourceCodeParserBackendDescriptor(
                    "context-aware", "Context aware", "1", "test", SourceLanguage.TYPESCRIPT);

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
                        SourceCodeParserCapabilityLevel.PARTIAL, version.versionHint(), false, List.of());
            }

            @Override
            public SourceCodeParserCapability capabilityFor(SourceCodeParserCapabilityRequest request) {
                return new SourceCodeParserCapability(backend, request.version(),
                        request.sourceRootOptional().isPresent()
                                ? SourceCodeParserCapabilityLevel.FULL
                                : SourceCodeParserCapabilityLevel.PARTIAL,
                        request.version().versionHint(), request.sourceRootOptional().isPresent(), List.of());
            }

            @Override
            public ParsedCodeProject parse(SourceCodeParseRequest request) {
                return new ParsedCodeProject("test", List.of(), List.of(), List.of(), List.of(), List.of());
            }
        };
    }
}
