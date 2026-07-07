package com.marcosmoreira.domainmodelstudio.application.sourcecode.python;

import static org.junit.jupiter.api.Assertions.assertEquals;

import com.marcosmoreira.domainmodelstudio.application.sourcecode.SourceLanguage;
import com.marcosmoreira.domainmodelstudio.application.sourcecode.SourceLanguageVersion;
import com.marcosmoreira.domainmodelstudio.application.sourcecode.capability.SourceCodeParserCapabilityLevel;
import java.util.List;
import java.util.Set;
import org.junit.jupiter.api.Test;

class Tanda046PythonPatchRangeRegressionTest {

    @Test
    void maximumMinorLineShouldIncludePatchReleasesButNotNextMinor() {
        var capability = new PythonEngineCapability(
                new PythonEngineIdentity("dms-python", "1", "3.13.5",
                        PythonEngineProtocol.PROTOCOL_VERSION, PythonEngineProtocol.SCHEMA_VERSION),
                true, true, "3.10", "3.13", Set.of("ast"), false, false, List.of());
        var policy = new PythonEngineCapabilityPolicy();

        assertEquals(SourceCodeParserCapabilityLevel.FULL,
                policy.assess(capability, SourceLanguageVersion.hinted(SourceLanguage.PYTHON, "3.13.5")).level());
        assertEquals(SourceCodeParserCapabilityLevel.UNSUPPORTED,
                policy.assess(capability, SourceLanguageVersion.hinted(SourceLanguage.PYTHON, "3.14.0")).level());
    }
}
