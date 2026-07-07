package com.marcosmoreira.domainmodelstudio.application.sourcecode.corpus;

import static org.junit.jupiter.api.Assertions.assertTrue;

import java.nio.file.Files;
import java.nio.file.Path;
import org.junit.jupiter.api.Test;

class Tanda046CorpusSourceContractTest {
    @Test
    void corpusShouldRemainExecutableAndNotAStaticDocumentationTable() throws Exception {
        String catalog = Files.readString(Path.of(
                "src/main/java/com/marcosmoreira/domainmodelstudio/application/sourcecode/corpus/DefaultSourceCodeCompatibilityParityCorpus.java"));
        String regression = Files.readString(Path.of(
                "src/test/java/com/marcosmoreira/domainmodelstudio/application/sourcecode/corpus/Tanda046CompatibilityParityCorpusRegressionTest.java"));
        assertTrue(catalog.contains("SourceCodeCorpusExpectation.relation"));
        assertTrue(catalog.contains("compatibilityVersion"));
        assertTrue(regression.contains("parser.parseDetailed"));
        assertTrue(regression.contains("SourceCodeCorpusAuditReport"));
    }
}
