package com.marcosmoreira.domainmodelstudio.application.sourcecode.python;

import static org.junit.jupiter.api.Assertions.assertFalse;
import static org.junit.jupiter.api.Assertions.assertTrue;

import java.nio.file.Files;
import java.nio.file.Path;
import org.junit.jupiter.api.Test;

class Tanda033PythonTypingStructureSourceTest {

    @Test
    void workerExtractsTypingInstanceConstructionAndStructuralBuildersWithoutExecution() throws Exception {
        String worker = Files.readString(Path.of("src/main/resources/sourcecode/python/dms-python-engine-v1.py"));

        assertTrue(worker.contains("typing-annotations"));
        assertTrue(worker.contains("instance-attributes"));
        assertTrue(worker.contains("constructor-assignments"));
        assertTrue(worker.contains("forward-references"));
        assertTrue(worker.contains("type-vars"));
        assertTrue(worker.contains("dataclasses"));
        assertTrue(worker.contains("named-tuples"));
        assertTrue(worker.contains("type-aliases"));
        assertTrue(worker.contains("_instance_members"));
        assertTrue(worker.contains("_type_ref"));
        assertFalse(worker.contains("exec("));
        assertFalse(worker.contains("eval("));
        assertFalse(worker.contains("importlib"));
        assertFalse(worker.contains("subprocess"));
    }

    @Test
    void mapperConsumesRecursiveTypeRefsAndCatalogDeclaresBoundedTypingSupport() throws Exception {
        String mapper = Files.readString(Path.of(
                "src/main/java/com/marcosmoreira/domainmodelstudio/infrastructure/sourcecode/python/PythonAstPayloadMapper.java"));
        String catalog = Files.readString(Path.of(
                "src/main/resources/com/marcosmoreira/domainmodelstudio/sourcecode/semantic/default-semantic-support-catalog-v1.json"));

        assertTrue(mapper.contains("typeRef(map.get(\"typeRef\"), type)"));
        assertTrue(mapper.contains("List<ParsedCodeTypeRef> arguments"));
        assertTrue(catalog.contains("\"id\": \"python-typing-structure\""));
        assertTrue(catalog.contains("\"id\": \"python-structural-builders\""));
        assertTrue(catalog.contains("\"revision\": \"2026.07."));
    }

    @Test
    void packagedResourcesDoNotContainPythonBytecodeCaches() throws Exception {
        Path resourceRoot = Path.of("src/main/resources/sourcecode/python");
        try (var stream = Files.walk(resourceRoot)) {
            assertFalse(stream.anyMatch(path -> path.getFileName().toString().equals("__pycache__")
                    || path.getFileName().toString().endsWith(".pyc")));
        }
    }
}
