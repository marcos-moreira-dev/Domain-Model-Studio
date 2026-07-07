package com.marcosmoreira.domainmodelstudio.application.sourcecode;

import static org.junit.jupiter.api.Assertions.assertFalse;
import static org.junit.jupiter.api.Assertions.assertTrue;

import org.junit.jupiter.api.Test;

class Tanda075ModerateRepositoryScopePolicyTest {

    @Test
    void practicalScopeIsExplicitWithoutPublishingAMagicFileLimit() {
        String guidance = SourceRepositoryPracticalScopePolicy.USER_GUIDANCE;

        assertTrue(guidance.contains("tamaño moderado"));
        assertTrue(guidance.contains("cancela"));
        assertFalse(guidance.matches(".*\\d+.*"));
    }
}
