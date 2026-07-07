package com.marcosmoreira.domainmodelstudio.application.sourcecode.capability;

import static org.junit.jupiter.api.Assertions.assertFalse;
import static org.junit.jupiter.api.Assertions.assertTrue;

import com.marcosmoreira.domainmodelstudio.application.sourcecode.SourceLanguage;
import com.marcosmoreira.domainmodelstudio.application.sourcecode.SourceLanguageVersion;
import java.util.List;
import org.junit.jupiter.api.Test;

class SourceCodeParserCapabilityTest {

    @Test
    void strictModeShouldRejectUnknownFidelityButAllowExplicitPartialFidelity() {
        var backend = new SourceCodeParserBackendDescriptor("ts", "TS", "1", "", SourceLanguage.TYPESCRIPT);
        var strict = new SourceLanguageVersion(SourceLanguage.TYPESCRIPT, "7.0", true);
        var unknown = new SourceCodeParserCapability(backend, strict, SourceCodeParserCapabilityLevel.UNKNOWN,
                "7", false, List.of("No revisado"));
        var partial = new SourceCodeParserCapability(backend, strict, SourceCodeParserCapabilityLevel.PARTIAL,
                "7", false, List.of("Subconjunto conocido"));

        assertFalse(unknown.usableForRequestedMode());
        assertTrue(partial.usableForRequestedMode());
        assertTrue(partial.requiresAttention());
    }
}
