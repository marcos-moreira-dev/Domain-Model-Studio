package com.marcosmoreira.domainmodelstudio.infrastructure.sourcecode.typescript.compilerapi;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertTrue;

import com.marcosmoreira.domainmodelstudio.application.sourcecode.SourceLanguage;
import com.marcosmoreira.domainmodelstudio.application.sourcecode.SourceLanguageVersion;
import com.marcosmoreira.domainmodelstudio.application.sourcecode.capability.SourceCodeParserCapabilityLevel;
import java.nio.file.Path;
import java.util.Optional;
import org.junit.jupiter.api.Test;

class TypeScriptCompilerApiTrustCapabilityTest {

    @Test
    void untrustedRuntimeShouldBeRejectedEvenWhenVersionMatches() {
        var runtime = new TypeScriptCompilerApiRuntime(
                "node", "v22", Path.of("fake-typescript.js"), "5.8.3",
                TypeScriptCompilerApiRuntimeOrigin.UNKNOWN,
                TypeScriptCompilerApiRuntimeTrust.UNTRUSTED);
        var capabilities = new TypeScriptCompilerApiBackendCapabilities(ignored -> Optional.of(runtime));

        var capability = capabilities.assess(
                com.marcosmoreira.domainmodelstudio.application.sourcecode.capability.SourceCodeParserCapabilityRequest
                        .withoutProjectContext(SourceLanguage.TYPESCRIPT,
                                SourceLanguageVersion.hinted(SourceLanguage.TYPESCRIPT, "5.8.3")));

        assertEquals(SourceCodeParserCapabilityLevel.UNSUPPORTED, capability.level());
        assertTrue(capability.findings().stream().anyMatch(value -> value.contains("confianza")));
    }
}
