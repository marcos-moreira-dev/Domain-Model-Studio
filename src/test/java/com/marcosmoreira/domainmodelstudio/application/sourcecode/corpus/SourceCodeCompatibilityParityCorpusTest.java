package com.marcosmoreira.domainmodelstudio.application.sourcecode.corpus;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertTrue;

import java.nio.file.Files;
import java.nio.file.Path;
import org.junit.jupiter.api.Test;

class SourceCodeCompatibilityParityCorpusTest {

    @Test
    void defaultCorpusShouldCoverVersionsFrameworksAndThreeLanguageParity() {
        var corpus = DefaultSourceCodeCompatibilityParityCorpus.create();
        var problems = new SourceCodeCompatibilityParityCorpusValidator().validate(corpus);

        assertTrue(problems.isEmpty(), () -> String.join(" | ", problems));
        assertEquals(17, corpus.cases().size());
        assertTrue(corpus.casesForAxis(SourceCodeCorpusAxis.LANGUAGE_VERSION).size() >= 8);
        assertTrue(corpus.casesForAxis(SourceCodeCorpusAxis.FRAMEWORK).size() >= 6);
        assertEquals(3, corpus.casesForAxis(SourceCodeCorpusAxis.SEMANTIC_PARITY).size());
    }

    @Test
    void checkedInMatrixShouldBeGeneratedFromSameExecutableCorpus() throws Exception {
        String expected = Files.readString(Path.of(
                "src/test/resources/source-import-corpus/compatibility-parity-v1/MATRIX.md"));
        String actual = new SourceCodeCorpusMatrixMarkdownFormatter()
                .format(DefaultSourceCodeCompatibilityParityCorpus.create());
        assertEquals(expected, actual);
    }
}
