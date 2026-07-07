package com.marcosmoreira.domainmodelstudio.application.sourcecode.python;

import static org.junit.jupiter.api.Assertions.assertTrue;

import java.nio.file.Files;
import java.nio.file.Path;
import org.junit.jupiter.api.Test;

/** Guardia sin dependencia de runtime externo para los fixes Python de Tanda 038. */
class Tanda038PythonCorrectnessSourceTest {

    @Test
    void workerShouldKeepGenericProtocolRelativeImportAndPep695Guards() throws Exception {
        String source = Files.readString(Path.of(
                "src/main/resources/sourcecode/python/dms-python-engine-v1.py"));

        assertTrue(source.contains("def _absolute_import_module("));
        assertTrue(source.contains("qualifiedName\": qualified or raw_qualified"));
        assertTrue(source.contains("local_type_parameters = {"));
        assertTrue(source.contains("set(excluded_names or []) | local_type_parameters"));
        assertTrue(source.contains("for marker in (\"[\", \"(\")"));
        assertTrue(source.contains("absolute-relative-import-resolution"));
        assertTrue(source.contains("pep695-local-type-parameter-filtering"));
    }
}
