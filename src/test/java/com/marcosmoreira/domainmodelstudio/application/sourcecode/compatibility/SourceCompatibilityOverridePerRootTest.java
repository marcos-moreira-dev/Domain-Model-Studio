package com.marcosmoreira.domainmodelstudio.application.sourcecode.compatibility;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertTrue;

import com.marcosmoreira.domainmodelstudio.application.sourcecode.SourceCodeImportRequest;
import com.marcosmoreira.domainmodelstudio.infrastructure.sourcecode.FileSystemSourceRootDetector;
import com.marcosmoreira.domainmodelstudio.infrastructure.sourcecode.compatibility.FileSystemSourceCompatibilityProfileDetector;

import java.nio.file.Files;
import java.nio.file.Path;
import java.util.List;

import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.io.TempDir;

class SourceCompatibilityOverridePerRootTest {
    @TempDir
    Path tempDir;

    @Test
    void explicitOverridesStayScopedToSourceRootAndPreserveDetectedEvidence() throws Exception {
        Path backend = Files.createDirectories(tempDir.resolve("backend"));
        Path frontend = Files.createDirectories(tempDir.resolve("frontend"));
        Files.writeString(backend.resolve("pom.xml"), """
                <project><properties><java.version>17</java.version></properties></project>
                """);
        Files.writeString(frontend.resolve("package.json"), """
                { "devDependencies": { "typescript": "5.4.5" } }
                """);

        var useCase = new DetectSourceCompatibilityProfilesUseCase(
                new FileSystemSourceRootDetector(),
                new FileSystemSourceCompatibilityProfileDetector());
        var request = new SourceCodeImportRequest(
                tempDir,
                List.of(),
                false,
                List.of(
                        new SourceCompatibilityOverride("backend-java", "java", "21"),
                        new SourceCompatibilityOverride("frontend-typescript", "typescript", "5.6.2")));

        var result = useCase.detect(request);
        var java = result.profileForSourceRoot("backend-java").orElseThrow();
        var typescript = result.profileForSourceRoot("frontend-typescript").orElseThrow();

        assertEquals("17", java.selection("java").orElseThrow().detectedVersion());
        assertEquals("21", java.effectiveVersion("java").orElseThrow());
        assertEquals("5.4.5", typescript.selection("typescript").orElseThrow().detectedVersion());
        assertEquals("5.6.2", typescript.effectiveVersion("typescript").orElseThrow());
        assertTrue(java.selection("java").orElseThrow().evidence().stream()
                .anyMatch(evidence -> evidence.kind() == CompatibilityEvidenceKind.USER_OVERRIDE));
    }

    @Test
    void orphanOverrideBecomesActionableDetectionWarningInsteadOfBeingSilentlyIgnored() throws Exception {
        Files.writeString(tempDir.resolve("pom.xml"), """
                <project><properties><java.version>21</java.version></properties></project>
                """);
        var useCase = new DetectSourceCompatibilityProfilesUseCase(
                new FileSystemSourceRootDetector(),
                new FileSystemSourceCompatibilityProfileDetector());

        var result = useCase.detect(new SourceCodeImportRequest(
                tempDir,
                List.of(),
                false,
                List.of(new SourceCompatibilityOverride("missing-root", "java", "17"))));

        assertTrue(result.warnings().stream().anyMatch(message -> message.startsWith("Override no aplicado:")));
    }
}
