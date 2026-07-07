package com.marcosmoreira.domainmodelstudio.regression;

import static org.junit.jupiter.api.Assertions.assertFalse;
import static org.junit.jupiter.api.Assertions.assertTrue;

import java.nio.file.Files;
import java.nio.file.Path;
import org.junit.jupiter.api.Test;

class Tanda048HistoricalRegressionSourceContractTest {

    @Test
    void fullstackGoldensShouldNotContainCheckoutSpecificPaths() throws Exception {
        Path expected = Path.of("src/test/resources/source-import-corpus/golden-snapshots-v2/expected");
        String neutral = Files.readString(expected.resolve("fullstack-semantic.neutral.snap"));
        String uml = Files.readString(expected.resolve("fullstack-semantic.uml.snap"));

        assertFalse(neutral.contains("/mnt/data/"));
        assertFalse(uml.contains("/mnt/data/"));
        assertTrue(neutral.contains("sourceRootPath=<ROOT:backend-java>"));
        assertTrue(uml.contains("Source root path: <ABS>"));
    }

    @Test
    void pathRedactionMustCoverExplicitAndSourceRootPaths() throws Exception {
        String source = Files.readString(Path.of(
                "src/test/java/com/marcosmoreira/domainmodelstudio/regression/SourceCodeGoldenSnapshot.java"));

        assertTrue(source.contains("EXPLICIT_ABSOLUTE_PATH"));
        assertTrue(source.contains("SOURCE_ROOT_PATH"));
        assertTrue(source.contains("isAbsolutePathText"));
    }
}
