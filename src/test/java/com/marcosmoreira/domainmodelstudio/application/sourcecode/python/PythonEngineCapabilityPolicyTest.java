package com.marcosmoreira.domainmodelstudio.application.sourcecode.python;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertTrue;

import com.marcosmoreira.domainmodelstudio.application.sourcecode.SourceLanguage;
import com.marcosmoreira.domainmodelstudio.application.sourcecode.SourceLanguageVersion;
import com.marcosmoreira.domainmodelstudio.application.sourcecode.capability.SourceCodeParserCapabilityLevel;
import java.util.List;
import java.util.Set;
import org.junit.jupiter.api.Test;

class PythonEngineCapabilityPolicyTest {
    private final PythonEngineCapabilityPolicy policy = new PythonEngineCapabilityPolicy();

    @Test
    void contractOnlyCapabilityMustNotPretendStructuralSupport() {
        var assessment = policy.assess(capability(false, "", ""),
                SourceLanguageVersion.hinted(SourceLanguage.PYTHON, "3.12"));

        assertEquals(SourceCodeParserCapabilityLevel.UNSUPPORTED, assessment.level());
        assertTrue(assessment.findings().stream().anyMatch(value -> value.contains("extracción estructural")));
    }

    @Test
    void availableStructuralCapabilityUsesDeclaredRangeInsteadOfHardcodedLatestVersion() {
        var capability = capability(true, "3.10", "3.13");

        assertEquals(SourceCodeParserCapabilityLevel.FULL,
                policy.assess(capability, SourceLanguageVersion.hinted(SourceLanguage.PYTHON, "3.12")).level());
        assertEquals(SourceCodeParserCapabilityLevel.UNSUPPORTED,
                policy.assess(capability, SourceLanguageVersion.hinted(SourceLanguage.PYTHON, "3.14")).level());
    }

    @Test
    void incompatibleProtocolIsRejected() {
        var capability = new PythonEngineCapability(
                new PythonEngineIdentity("dms-python-engine", "1", "3.12", "9.0", 1),
                true, true, "3.10", "3.13", Set.of(), false, false, List.of());

        assertEquals(SourceCodeParserCapabilityLevel.UNSUPPORTED,
                policy.assess(capability, SourceLanguageVersion.hinted(SourceLanguage.PYTHON, "3.12")).level());
    }

    private static PythonEngineCapability capability(boolean structural, String min, String max) {
        return new PythonEngineCapability(
                new PythonEngineIdentity(PythonEngineProtocol.ENGINE_ID, "1", "3.12.4",
                        PythonEngineProtocol.PROTOCOL_VERSION, PythonEngineProtocol.SCHEMA_VERSION),
                true, structural, min, max, Set.of("no-project-execution"), false, false, List.of());
    }
}
