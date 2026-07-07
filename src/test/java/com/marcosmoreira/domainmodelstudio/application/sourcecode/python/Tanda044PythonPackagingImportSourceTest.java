package com.marcosmoreira.domainmodelstudio.application.sourcecode.python;

import static org.junit.jupiter.api.Assertions.assertTrue;

import java.nio.file.Files;
import java.nio.file.Path;
import org.junit.jupiter.api.Test;

/** Guardia fuente de capacidades del worker Python Tanda 044. */
class Tanda044PythonPackagingImportSourceTest {
    @Test
    void workerPublishesPackagingAndModuleBindingCapabilities() throws Exception {
        String worker = Files.readString(Path.of("src/main/resources/sourcecode/python/dms-python-engine-v1.py"));
        assertTrue(worker.contains("ENGINE_VERSION"));
        assertTrue(worker.contains("module-binding-alias-resolution"));
        assertTrue(worker.contains("src-layout-import-roots"));
        assertTrue(worker.contains("pep420-namespace-packages"));
    }
}
