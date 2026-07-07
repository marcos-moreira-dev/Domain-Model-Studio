package com.marcosmoreira.domainmodelstudio.application.sourcecode.python;

import static org.junit.jupiter.api.Assertions.assertFalse;
import static org.junit.jupiter.api.Assertions.assertTrue;

import java.nio.file.Files;
import java.nio.file.Path;
import org.junit.jupiter.api.Test;

class Tanda032PythonAstSourceTest {

    @Test
    void workerUsesStdlibAstAndAdvertisesRealStructuralCapability() throws Exception {
        String worker = Files.readString(Path.of("src/main/resources/sourcecode/python/dms-python-engine-v1.py"));

        assertTrue(worker.contains("import ast"));
        assertTrue(worker.contains("ast.parse("));
        assertTrue(worker.contains("\"structuralAnalysisAvailable\": True"));
        assertTrue(worker.contains("\"python-stdlib-ast\""));
        assertTrue(worker.contains("_visit_classes"));
        assertTrue(worker.contains("multiple-inheritance"));
        assertFalse(worker.contains("exec("));
        assertFalse(worker.contains("eval("));
        assertFalse(worker.contains("importlib"));
        assertFalse(worker.contains("subprocess"));
    }

    @Test
    void adapterMapsPayloadAndCatalogDeclaresBoundedPythonAstSupport() throws Exception {
        String adapter = Files.readString(Path.of(
                "src/main/java/com/marcosmoreira/domainmodelstudio/infrastructure/sourcecode/python/PythonEngineContractSourceCodeParserAdapter.java"));
        String mapper = Files.readString(Path.of(
                "src/main/java/com/marcosmoreira/domainmodelstudio/infrastructure/sourcecode/python/PythonAstPayloadMapper.java"));
        String catalog = Files.readString(Path.of(
                "src/main/resources/com/marcosmoreira/domainmodelstudio/sourcecode/semantic/default-semantic-support-catalog-v1.json"));

        assertTrue(adapter.contains("PythonAstPayloadMapper"));
        assertTrue(adapter.contains("engine.analyze"));
        assertTrue(mapper.contains("ParsedCodeType"));
        assertTrue(mapper.contains("ParsedCodeRelation"));
        assertTrue(catalog.contains("\"id\": \"python-types\""));
        assertTrue(catalog.contains("\"id\": \"python-members\""));
        assertTrue(catalog.contains("atributos self.*"));
    }
}
