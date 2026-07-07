package com.marcosmoreira.domainmodelstudio.application.sourcecode.compatibility;

import com.marcosmoreira.domainmodelstudio.application.sourcecode.SourceCodeImportRequest;
import com.marcosmoreira.domainmodelstudio.application.sourcecode.SourceLanguage;
import com.marcosmoreira.domainmodelstudio.application.sourcecode.SourceLanguageVersion;
import com.marcosmoreira.domainmodelstudio.infrastructure.sourcecode.FileSystemSourceRootDetector;
import com.marcosmoreira.domainmodelstudio.infrastructure.sourcecode.compatibility.FileSystemSourceCompatibilityProfileDetector;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.io.TempDir;

import java.nio.file.Files;
import java.nio.file.Path;
import java.util.List;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertTrue;

class DetectSourceCompatibilityProfilesUseCaseTest {
    @TempDir
    Path tempDir;

    @Test
    void existingPreferredLanguageVersionBecomesAuditableOverrideOverDetection() throws Exception {
        Files.writeString(tempDir.resolve("package.json"), """
                { "devDependencies": { "typescript": "5.4.5" } }
                """);
        Files.writeString(tempDir.resolve("tsconfig.json"), "{}");

        var useCase = new DetectSourceCompatibilityProfilesUseCase(
                new FileSystemSourceRootDetector(),
                new FileSystemSourceCompatibilityProfileDetector()
        );
        var result = useCase.detect(new SourceCodeImportRequest(
                tempDir,
                List.of(SourceLanguageVersion.hinted(SourceLanguage.TYPESCRIPT, "5.6.2")),
                false
        ));

        var profile = result.profiles().getFirst();
        assertEquals(CompatibilityProfileMode.AUTO_WITH_OVERRIDES, profile.mode());
        assertEquals("5.4.5", profile.selection("typescript").orElseThrow().detectedVersion());
        assertEquals("5.6.2", profile.effectiveVersion("typescript").orElseThrow());
        assertTrue(profile.selection("typescript").orElseThrow().evidence().stream()
                .anyMatch(evidence -> evidence.kind() == CompatibilityEvidenceKind.USER_OVERRIDE));
    }
    @Test
    void detectsIndependentProfilesForJavaTypescriptAndPythonModules() throws Exception {
        Path backend = Files.createDirectories(tempDir.resolve("backend"));
        Path frontend = Files.createDirectories(tempDir.resolve("frontend"));
        Path analytics = Files.createDirectories(tempDir.resolve("analytics"));
        Files.writeString(backend.resolve("pom.xml"), """
                <project><properties><java.version>21</java.version></properties></project>
                """);
        Files.writeString(frontend.resolve("package.json"), """
                { "devDependencies": { "typescript": "5.5.4" } }
                """);
        Files.writeString(analytics.resolve("pyproject.toml"), """
                [project]
                requires-python = ">=3.11"
                """);
        Files.writeString(analytics.resolve(".python-version"), "3.12.4\n");

        var useCase = new DetectSourceCompatibilityProfilesUseCase(
                new FileSystemSourceRootDetector(),
                new FileSystemSourceCompatibilityProfileDetector()
        );
        var result = useCase.detect(SourceCodeImportRequest.flexible(tempDir));

        assertEquals(3, result.profiles().size());
        assertTrue(result.profiles().stream().anyMatch(profile -> profile.sourceLanguage() == SourceLanguage.JAVA
                && profile.effectiveVersion("java").orElse("").equals("21")));
        assertTrue(result.profiles().stream().anyMatch(profile -> profile.sourceLanguage() == SourceLanguage.TYPESCRIPT
                && profile.effectiveVersion("typescript").orElse("").equals("5.5.4")));
        assertTrue(result.profiles().stream().anyMatch(profile -> profile.sourceLanguage() == SourceLanguage.PYTHON
                && profile.effectiveVersion("python").orElse("").equals("3.12.4")));
    }

}
