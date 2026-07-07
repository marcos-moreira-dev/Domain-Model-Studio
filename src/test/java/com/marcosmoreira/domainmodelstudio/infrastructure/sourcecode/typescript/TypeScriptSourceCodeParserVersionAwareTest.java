package com.marcosmoreira.domainmodelstudio.infrastructure.sourcecode.typescript;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertFalse;
import static org.junit.jupiter.api.Assertions.assertTrue;

import com.marcosmoreira.domainmodelstudio.application.sourcecode.SourceLanguage;
import com.marcosmoreira.domainmodelstudio.application.sourcecode.SourceLanguageVersion;
import com.marcosmoreira.domainmodelstudio.application.sourcecode.capability.SourceCodeParserCapabilityLevel;
import org.junit.jupiter.api.Test;

class TypeScriptSourceCodeParserVersionAwareTest {
    private final TypeScriptSourceCodeParserAdapter parser = new TypeScriptSourceCodeParserAdapter();

    @Test
    void reviewedTypeScriptVersionShouldBePartialBecauseBackendIsNotCompilerApi() {
        var capability = parser.capabilityFor(SourceLanguage.TYPESCRIPT,
                SourceLanguageVersion.hinted(SourceLanguage.TYPESCRIPT, "6.0"));

        assertEquals(SourceCodeParserCapabilityLevel.PARTIAL, capability.level());
        assertFalse(capability.syntaxVersionEnforced());
        assertTrue(capability.requiresAttention());
    }

    @Test
    void unreviewedFutureMajorShouldBeUnknownAndStrictModeShouldNotRunIt() {
        var strictFuture = new SourceLanguageVersion(SourceLanguage.TYPESCRIPT, "7.0", true);
        var capability = parser.capabilityFor(SourceLanguage.TYPESCRIPT, strictFuture);

        assertEquals(SourceCodeParserCapabilityLevel.UNKNOWN, capability.level());
        assertFalse(parser.supports(SourceLanguage.TYPESCRIPT, strictFuture));
    }
}
