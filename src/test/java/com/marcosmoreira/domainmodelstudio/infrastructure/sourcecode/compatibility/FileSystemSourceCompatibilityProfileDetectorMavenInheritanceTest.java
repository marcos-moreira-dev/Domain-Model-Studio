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

class FileSystemSourceCompatibilityProfileDetectorMavenInheritanceTest {
    private final FileSystemSourceCompatibilityProfileDetector detector = new FileSystemSourceCompatibilityProfileDetector();

    @TempDir
    Path tempDir;

    @Test
    void resolvesInheritedPropertiesWithoutPromotingParentEvidenceToLocalAuthority() throws Exception {
        Files.writeString(tempDir.resolve("pom.xml"), """
                <project>
                  <modelVersion>4.0.0</modelVersion>
                  <groupId>com.example</groupId>
                  <artifactId>parent</artifactId>
                  <version>1.0.0</version>
                  <packaging>pom</packaging>
                  <properties>
                    <java.version>17</java.version>
                    <lombok.version>1.18.32</lombok.version>
                  </properties>
                </project>
                """);
        Path backend = Files.createDirectories(tempDir.resolve("backend"));
        Files.writeString(backend.resolve("pom.xml"), """
                <project>
                  <modelVersion>4.0.0</modelVersion>
                  <parent>
                    <groupId>com.example</groupId>
                    <artifactId>parent</artifactId>
                    <version>1.0.0</version>
                    <relativePath>../pom.xml</relativePath>
                  </parent>
                  <artifactId>backend</artifactId>
                  <dependencies>
                    <dependency>
                      <groupId>org.projectlombok</groupId>
                      <artifactId>lombok</artifactId>
                      <version>${lombok.version}</version>
                    </dependency>
                  </dependencies>
                </project>
                """);

        var result = detector.detect(new SourceCompatibilityDetectionRequest(
                tempDir,
                List.of(root(backend)),
                CompatibilityProfileMode.AUTO
        ));

        var profile = result.profiles().getFirst();
        var java = profile.selection("java").orElseThrow();
        assertEquals("17", java.detectedVersion());
        assertEquals(ParsedCodeConfidence.MEDIUM, java.detectionConfidence());
        assertTrue(java.evidence().stream().anyMatch(e -> e.kind() == CompatibilityEvidenceKind.INHERITED_DESCRIPTOR));
        assertEquals("1.18.32", profile.effectiveVersion("lombok").orElseThrow());
        assertTrue(profile.selection("lombok").orElseThrow().evidence().stream()
                .anyMatch(e -> e.kind() == CompatibilityEvidenceKind.BUILD_DESCRIPTOR));
        assertTrue(result.warnings().isEmpty());
    }

    @Test
    void localJavaOverrideWinsOverInheritedParentProperty() throws Exception {
        Files.writeString(tempDir.resolve("pom.xml"), """
                <project>
                  <modelVersion>4.0.0</modelVersion>
                  <groupId>com.example</groupId><artifactId>parent</artifactId><version>1</version>
                  <properties><java.version>17</java.version></properties>
                </project>
                """);
        Path backend = Files.createDirectories(tempDir.resolve("backend"));
        Files.writeString(backend.resolve("pom.xml"), """
                <project>
                  <modelVersion>4.0.0</modelVersion>
                  <parent><groupId>com.example</groupId><artifactId>parent</artifactId><version>1</version></parent>
                  <artifactId>backend</artifactId>
                  <properties><java.version>21</java.version></properties>
                </project>
                """);

        var result = detector.detect(new SourceCompatibilityDetectionRequest(
                tempDir, List.of(root(backend)), CompatibilityProfileMode.AUTO));

        assertEquals("21", result.profiles().getFirst().effectiveVersion("java").orElseThrow());
        assertTrue(result.warnings().isEmpty());
    }

    private SourceRoot root(Path path) {
        return new SourceRoot("backend-java", "backend", path, SourceRootKind.BACKEND,
                List.of(SourceLanguageVersion.flexible(SourceLanguage.JAVA)));
    }
}
