package com.marcosmoreira.domainmodelstudio.infrastructure.sourcecode.compatibility;

import com.marcosmoreira.domainmodelstudio.application.sourcecode.SourceLanguage;
import com.marcosmoreira.domainmodelstudio.application.sourcecode.SourceLanguageVersion;
import com.marcosmoreira.domainmodelstudio.application.sourcecode.SourceRoot;
import com.marcosmoreira.domainmodelstudio.application.sourcecode.SourceRootKind;
import com.marcosmoreira.domainmodelstudio.application.sourcecode.compatibility.CompatibilityEvidenceKind;
import com.marcosmoreira.domainmodelstudio.application.sourcecode.compatibility.CompatibilityProfileMode;
import com.marcosmoreira.domainmodelstudio.application.sourcecode.compatibility.SourceCompatibilityDetectionRequest;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.io.TempDir;

import java.nio.file.Files;
import java.nio.file.Path;
import java.util.List;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertTrue;

class FileSystemSourceCompatibilityProfileDetectorPythonTest {
    private final FileSystemSourceCompatibilityProfileDetector detector = new FileSystemSourceCompatibilityProfileDetector();

    @TempDir
    Path tempDir;

    @Test
    void detectsPinnedPythonAndFrameworksFromPyprojectRequirementsAndPoetryLock() throws Exception {
        Files.writeString(tempDir.resolve(".python-version"), "3.12.4\n");
        Files.writeString(tempDir.resolve("pyproject.toml"), """
                [project]
                requires-python = ">=3.11"
                dependencies = ["fastapi>=0.110", "pydantic>=2.7"]

                [tool.poetry.dependencies]
                sqlalchemy = "^2.0"
                """);
        Files.writeString(tempDir.resolve("requirements.txt"), "django==5.0.6\n");
        Files.writeString(tempDir.resolve("poetry.lock"), """
                [[package]]
                name = "fastapi"
                version = "0.111.0"

                [[package]]
                name = "pydantic"
                version = "2.7.4"
                """);

        var result = detector.detect(new SourceCompatibilityDetectionRequest(
                tempDir,
                List.of(new SourceRoot("analytics-python", "analytics", tempDir, SourceRootKind.BACKEND,
                        List.of(SourceLanguageVersion.flexible(SourceLanguage.PYTHON)))),
                CompatibilityProfileMode.AUTO
        ));

        var profile = result.profiles().getFirst();
        assertEquals("3.12.4", profile.effectiveVersion("python").orElseThrow());
        assertEquals("0.111.0", profile.effectiveVersion("fastapi").orElseThrow());
        assertEquals("2.7.4", profile.effectiveVersion("pydantic").orElseThrow());
        assertEquals("5.0.6", profile.effectiveVersion("django").orElseThrow());
        assertEquals("^2.0", profile.effectiveVersion("sqlalchemy").orElseThrow());
        assertTrue(profile.selection("fastapi").orElseThrow().evidence().stream()
                .anyMatch(evidence -> evidence.kind() == CompatibilityEvidenceKind.LOCK_FILE));
        assertTrue(result.warnings().isEmpty());
    }
}
