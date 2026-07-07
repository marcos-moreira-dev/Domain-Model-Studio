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

class FileSystemSourceCompatibilityProfileDetectorWorkspaceTest {
    private final FileSystemSourceCompatibilityProfileDetector detector = new FileSystemSourceCompatibilityProfileDetector();

    @TempDir
    Path tempDir;

    @Test
    void nestedNpmWorkspaceUsesRootLockfileExactVersionsAndKeepsWorkspaceEvidence() throws Exception {
        Path web = Files.createDirectories(tempDir.resolve("apps/web"));
        Files.writeString(tempDir.resolve("package.json"), """
                {
                  "private": true,
                  "workspaces": ["apps/*"],
                  "devDependencies": { "typescript": "^5.4.0" },
                  "dependencies": { "@angular/core": "^18.2.0" }
                }
                """);
        Files.writeString(web.resolve("package.json"), """
                {
                  "dependencies": { "@angular/core": "^18.2.0" },
                  "devDependencies": { "typescript": "^5.4.0" }
                }
                """);
        Files.writeString(tempDir.resolve("package-lock.json"), """
                {
                  "lockfileVersion": 3,
                  "packages": {
                    "apps/web": { "name": "web" },
                    "node_modules/typescript": { "version": "5.4.5" },
                    "node_modules/@angular/core": { "version": "18.2.3" }
                  }
                }
                """);

        var result = detector.detect(new SourceCompatibilityDetectionRequest(
                tempDir, List.of(root(web)), CompatibilityProfileMode.AUTO));

        var profile = result.profiles().getFirst();
        assertEquals("5.4.5", profile.effectiveVersion("typescript").orElseThrow());
        assertEquals("18.2.3", profile.effectiveVersion("angular").orElseThrow());
        assertTrue(profile.selection("typescript").orElseThrow().evidence().stream()
                .anyMatch(e -> e.kind() == CompatibilityEvidenceKind.WORKSPACE_DESCRIPTOR));
        assertTrue(profile.selection("typescript").orElseThrow().evidence().stream()
                .anyMatch(e -> e.kind() == CompatibilityEvidenceKind.LOCK_FILE));
        assertTrue(result.warnings().isEmpty());
    }

    @Test
    void pnpmWorkspaceReadsImporterVersionForTheSpecificModule() throws Exception {
        Path web = Files.createDirectories(tempDir.resolve("apps/web"));
        Files.writeString(tempDir.resolve("pnpm-workspace.yaml"), """
                packages:
                  - 'apps/*'
                """);
        Files.writeString(web.resolve("package.json"), """
                { "dependencies": { "@angular/core": "^18.2.0" }, "devDependencies": { "typescript": "^5.4.0" } }
                """);
        Files.writeString(tempDir.resolve("pnpm-lock.yaml"), """
                lockfileVersion: '9.0'
                importers:
                  apps/web:
                    dependencies:
                      '@angular/core':
                        specifier: ^18.2.0
                        version: 18.2.3
                    devDependencies:
                      typescript:
                        specifier: ^5.4.0
                        version: 5.4.5
                """);

        var result = detector.detect(new SourceCompatibilityDetectionRequest(
                tempDir, List.of(root(web)), CompatibilityProfileMode.AUTO));

        assertEquals("5.4.5", result.profiles().getFirst().effectiveVersion("typescript").orElseThrow());
        assertEquals("18.2.3", result.profiles().getFirst().effectiveVersion("angular").orElseThrow());
        assertTrue(result.warnings().isEmpty());
    }

    @Test
    void workspaceProtocolIsEvidenceButNeverPretendsToBeAConcreteVersion() throws Exception {
        Path web = Files.createDirectories(tempDir.resolve("apps/web"));
        Files.writeString(tempDir.resolve("package.json"), """
                { "workspaces": ["apps/*"] }
                """);
        Files.writeString(web.resolve("package.json"), """
                { "devDependencies": { "typescript": "workspace:*" } }
                """);

        var result = detector.detect(new SourceCompatibilityDetectionRequest(
                tempDir, List.of(root(web)), CompatibilityProfileMode.AUTO));

        assertTrue(result.profiles().getFirst().effectiveVersion("typescript").isEmpty());
        assertTrue(result.profiles().getFirst().selection("typescript").orElseThrow().evidence().stream()
                .anyMatch(e -> e.observedValue().equals("workspace:*")));
    }

    private SourceRoot root(Path path) {
        return new SourceRoot("frontend-typescript", "frontend", path, SourceRootKind.FRONTEND,
                List.of(SourceLanguageVersion.flexible(SourceLanguage.TYPESCRIPT)));
    }
}
