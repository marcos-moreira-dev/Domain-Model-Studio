package com.marcosmoreira.domainmodelstudio.application.sourcecode.incremental;

import static org.junit.jupiter.api.Assertions.assertTrue;

import java.nio.file.Files;
import java.nio.file.Path;
import org.junit.jupiter.api.Test;

class Tanda047IncrementalCacheSourceContractTest {

    @Test
    void bootstrapShouldWireBoundedInMemoryCacheAndParserShouldNormalizeAfterPartitionReuse() throws Exception {
        String factory = Files.readString(Path.of(
                "src/main/java/com/marcosmoreira/domainmodelstudio/bootstrap/ApplicationServicesFactory.java"));
        String parser = Files.readString(Path.of(
                "src/main/java/com/marcosmoreira/domainmodelstudio/application/sourcecode/SourceCodeProjectParserUseCase.java"));

        assertTrue(factory.contains("new InMemorySourceCodeIncrementalParseCache()"));
        assertTrue(parser.contains("incrementalCache.getOrCompute"));
        assertTrue(parser.contains("ParsedCodeProject normalized = normalizer.normalize(raw)"));
        assertTrue(parser.contains("Reutilizando análisis"));
    }
}
