package com.marcosmoreira.domainmodelstudio.application.sourcecode.python;

import static org.junit.jupiter.api.Assertions.assertFalse;
import static org.junit.jupiter.api.Assertions.assertTrue;

import java.nio.file.Files;
import java.nio.file.Path;
import org.junit.jupiter.api.Test;

class Tanda031PythonEngineContractSourceTest {

    @Test
    void workerContractRemainsVersionedIsolatedAndDoesNotExecuteProjectCode() throws Exception {
        String worker = Files.readString(Path.of("src/main/resources/sourcecode/python/dms-python-engine-v1.py"));
        String engine = Files.readString(Path.of(
                "src/main/java/com/marcosmoreira/domainmodelstudio/infrastructure/sourcecode/python/ExternalPythonAnalysisEngine.java"));

        assertTrue(worker.contains("SCHEMA_VERSION = 1"));
        assertTrue(worker.contains("PROTOCOL_VERSION = \"1.0\""));
        assertTrue(worker.contains("\"projectExecutionAllowed\": False"));
        assertTrue(worker.contains("\"projectImportsAllowed\": False"));
        assertFalse(worker.contains("exec("));
        assertFalse(worker.contains("eval("));
        assertFalse(worker.contains("importlib"));
        assertFalse(worker.contains("runpy"));
        assertFalse(worker.contains("subprocess"));
        assertTrue(engine.contains("command.add(\"-I\")"));
        assertTrue(engine.contains("command.add(\"-S\")"));
        assertTrue(engine.contains("command.add(\"-B\")"));
    }

    @Test
    void bootstrapKeepsVersionedCapabilityPolicyAfterAstActivation() throws Exception {
        String factory = Files.readString(Path.of(
                "src/main/java/com/marcosmoreira/domainmodelstudio/bootstrap/ApplicationServicesFactory.java"));
        String adapter = Files.readString(Path.of(
                "src/main/java/com/marcosmoreira/domainmodelstudio/infrastructure/sourcecode/python/PythonEngineContractSourceCodeParserAdapter.java"));
        String catalog = Files.readString(Path.of(
                "src/main/resources/com/marcosmoreira/domainmodelstudio/sourcecode/semantic/default-semantic-support-catalog-v1.json"));

        assertTrue(factory.contains("new PythonEngineContractSourceCodeParserAdapter()"));
        assertTrue(adapter.contains("PythonEngineCapabilityPolicy"));
        assertTrue(adapter.contains("PythonAstPayloadMapper"));
        assertTrue(catalog.contains("\"technologyId\": \"python\""));
        assertTrue(catalog.contains("\"id\": \"python-types\""));
    }
}
