package com.marcosmoreira.domainmodelstudio.application.sourcecode;

import org.junit.jupiter.api.Test;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertTrue;

class SourceLanguagePythonContractTest {

    @Test
    void reservesPythonLanguageIdentityBeforeParserImplementation() {
        assertEquals(SourceLanguage.PYTHON, SourceLanguage.fromId("python"));
        assertTrue(SourceLanguage.PYTHON.matchesFileName("models.py"));
        assertTrue(SourceLanguage.PYTHON.matchesFileName("types.pyi"));
    }
}
