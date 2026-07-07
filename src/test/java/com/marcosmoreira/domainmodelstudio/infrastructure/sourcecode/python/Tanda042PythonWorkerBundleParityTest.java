package com.marcosmoreira.domainmodelstudio.infrastructure.sourcecode.python;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertTrue;

import java.nio.file.Files;
import java.nio.file.Path;
import java.util.List;
import org.junit.jupiter.api.Test;

class Tanda042PythonWorkerBundleParityTest {
    private static final Path ROOT = Path.of("src/main/resources/sourcecode/python");
    private static final List<String> PARTS = List.of(
            "00_protocol.pyfrag",
            "10_types.pyfrag",
            "20_relations.pyfrag",
            "30_members.pyfrag",
            "40_extraction.pyfrag",
            "50_runtime.pyfrag");

    @Test
    void deployedWorkerMustBeExactlyReproducibleFromReviewableFragments() throws Exception {
        StringBuilder assembled = new StringBuilder();
        for (String part : PARTS) {
            Path path = ROOT.resolve("worker-src").resolve(part);
            assertTrue(Files.isRegularFile(path), "Falta fragmento: " + part);
            long lines;
            try (var stream = Files.lines(path)) {
                lines = stream.count();
            }
            assertTrue(lines <= 450, () -> part + " supera 450 líneas: " + lines);
            assembled.append(Files.readString(path));
        }
        assertEquals(Files.readString(ROOT.resolve("dms-python-engine-v1.py")), assembled.toString());
    }
}
