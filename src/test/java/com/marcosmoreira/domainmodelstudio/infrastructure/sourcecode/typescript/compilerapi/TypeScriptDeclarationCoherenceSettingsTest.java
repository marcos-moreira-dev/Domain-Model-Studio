package com.marcosmoreira.domainmodelstudio.infrastructure.sourcecode.typescript.compilerapi;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertThrows;

import org.junit.jupiter.api.Test;

class TypeScriptDeclarationCoherenceSettingsTest {
    @Test
    void invalidPolicyTextShouldFallBackConservatively() {
        assertEquals(TypeScriptDeclarationCoherencePolicy.AUTO,
                TypeScriptDeclarationCoherencePolicy.parse("invented", TypeScriptDeclarationCoherencePolicy.AUTO));
    }

    @Test
    void policyParserShouldAcceptHyphenatedNames() {
        assertEquals(TypeScriptDeclarationCoherencePolicy.SOURCE_FIRST,
                TypeScriptDeclarationCoherencePolicy.parse("source-first", TypeScriptDeclarationCoherencePolicy.AUTO));
    }

    @Test
    void toleranceShouldRejectOutOfContractValues() {
        assertThrows(IllegalArgumentException.class,
                () -> new TypeScriptDeclarationCoherenceSettings(TypeScriptDeclarationCoherencePolicy.AUTO, -1));
        assertThrows(IllegalArgumentException.class,
                () -> new TypeScriptDeclarationCoherenceSettings(TypeScriptDeclarationCoherencePolicy.AUTO, 60_001));
    }
}
