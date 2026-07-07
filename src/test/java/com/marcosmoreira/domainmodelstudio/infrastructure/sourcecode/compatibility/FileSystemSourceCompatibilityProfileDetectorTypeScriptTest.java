package com.marcosmoreira.domainmodelstudio.infrastructure.sourcecode.compatibility;

import com.marcosmoreira.domainmodelstudio.application.sourcecode.ParsedCodeConfidence;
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

class FileSystemSourceCompatibilityProfileDetectorTypeScriptTest {
    private final FileSystemSourceCompatibilityProfileDetector detector = new FileSystemSourceCompatibilityProfileDetector();

    @TempDir
    Path tempDir;

    @Test
    void lockfileExactVersionsWinOverPackageRangesWithoutLosingEvidence() throws Exception {
        Files.writeString(tempDir.resolve("package.json"), """
                {
                  "devDependencies": { "typescript": "^5.4.0" },
                  "dependencies": {
                    "@angular/core": "^18.2.0",
                    "rxjs": "~7.8.0"
                  }
                }
                """);
        Files.writeString(tempDir.resolve("package-lock.json"), """
                {
                  "lockfileVersion": 3,
                  "packages": {
                    "node_modules/typescript": { "version": "5.4.5" },
                    "node_modules/@angular/core": { "version": "18.2.3" },
                    "node_modules/rxjs": { "version": "7.8.1" }
                  }
                }
                """);

        var result = detector.detect(new SourceCompatibilityDetectionRequest(
                tempDir,
                List.of(new SourceRoot("frontend-typescript", "frontend", tempDir, SourceRootKind.FRONTEND,
                        List.of(SourceLanguageVersion.flexible(SourceLanguage.TYPESCRIPT)))),
                CompatibilityProfileMode.AUTO
        ));

        var profile = result.profiles().getFirst();
        assertEquals("5.4.5", profile.effectiveVersion("typescript").orElseThrow());
        assertEquals("18.2.3", profile.effectiveVersion("angular").orElseThrow());
        assertEquals("7.8.1", profile.effectiveVersion("rxjs").orElseThrow());
        var typescript = profile.selection("typescript").orElseThrow();
        assertEquals(ParsedCodeConfidence.HIGH, typescript.detectionConfidence());
        assertTrue(typescript.evidence().stream().anyMatch(evidence -> evidence.kind() == CompatibilityEvidenceKind.LOCK_FILE));
        assertTrue(typescript.evidence().stream().anyMatch(evidence -> evidence.kind() == CompatibilityEvidenceKind.BUILD_DESCRIPTOR));
        assertTrue(result.warnings().isEmpty());
    }
}
