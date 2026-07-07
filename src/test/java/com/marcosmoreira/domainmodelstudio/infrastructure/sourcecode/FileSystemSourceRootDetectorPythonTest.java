package com.marcosmoreira.domainmodelstudio.infrastructure.sourcecode;

import com.marcosmoreira.domainmodelstudio.application.sourcecode.SourceCodeImportRequest;
import com.marcosmoreira.domainmodelstudio.application.sourcecode.SourceLanguage;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.io.TempDir;

import java.nio.file.Files;
import java.nio.file.Path;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertTrue;

class FileSystemSourceRootDetectorPythonTest {
    @TempDir
    Path tempDir;

    @Test
    void detectsPythonModuleFromPyprojectAndFallbackPyFiles() throws Exception {
        Path module = Files.createDirectories(tempDir.resolve("analytics"));
        Files.writeString(module.resolve("pyproject.toml"), "[project]\nrequires-python = \">=3.11\"\n");
        Files.writeString(module.resolve("service.py"), "class Service: pass\n");

        var result = new FileSystemSourceRootDetector().detect(SourceCodeImportRequest.flexible(tempDir));

        assertEquals(1, result.rootsFor(SourceLanguage.PYTHON).size());
        assertTrue(result.rootsFor(SourceLanguage.PYTHON).getFirst().id().contains("python"));
    }
}
