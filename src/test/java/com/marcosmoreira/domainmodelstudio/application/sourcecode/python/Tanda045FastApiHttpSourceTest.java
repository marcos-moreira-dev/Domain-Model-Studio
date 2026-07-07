package com.marcosmoreira.domainmodelstudio.application.sourcecode.python;

import static org.junit.jupiter.api.Assertions.assertFalse;
import static org.junit.jupiter.api.Assertions.assertTrue;

import java.nio.file.Files;
import java.nio.file.Path;
import org.junit.jupiter.api.Test;

class Tanda045FastApiHttpSourceTest {
    @Test
    void workerRemainsFrameworkNeutralAndRuntimeOwnsFastApiSemantics() throws Exception {
        String worker = Files.readString(Path.of(
                "src/main/resources/sourcecode/python/dms-python-engine-v1.py"));
        String plugin = Files.readString(Path.of(
                "src/main/java/com/marcosmoreira/domainmodelstudio/infrastructure/sourcecode/python/PythonFastApiHttpSemanticEnricher.java"));
        String policy = Files.readString(Path.of(
                "src/main/java/com/marcosmoreira/domainmodelstudio/application/sourcecode/ParsedCodeApiRelationInferencePolicy.java"));

        assertFalse(worker.toLowerCase().contains("fastapi"));
        assertTrue(plugin.contains("SemanticPluginIds.FASTAPI_HTTP"));
        assertTrue(plugin.contains("python.assignmentCall"));
        assertTrue(policy.contains("ParsedCodeMetadataKeys.API_ENDPOINTS"));
    }
}
