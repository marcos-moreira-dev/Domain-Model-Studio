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
import static org.junit.jupiter.api.Assertions.assertFalse;
import static org.junit.jupiter.api.Assertions.assertTrue;

class FileSystemSourceCompatibilityProfileDetectorJavaTest {
    private final FileSystemSourceCompatibilityProfileDetector detector = new FileSystemSourceCompatibilityProfileDetector();

    @TempDir
    Path tempDir;

    @Test
    void detectsJavaSpringBootLombokAndJpaFromMavenWithEvidence() throws Exception {
        Files.writeString(tempDir.resolve("pom.xml"), """
                <project xmlns="http://maven.apache.org/POM/4.0.0">
                  <modelVersion>4.0.0</modelVersion>
                  <parent>
                    <groupId>org.springframework.boot</groupId>
                    <artifactId>spring-boot-starter-parent</artifactId>
                    <version>3.3.2</version>
                  </parent>
                  <properties>
                    <java.version>21</java.version>
                    <lombok.version>1.18.34</lombok.version>
                  </properties>
                  <dependencies>
                    <dependency>
                      <groupId>org.projectlombok</groupId>
                      <artifactId>lombok</artifactId>
                      <version>${lombok.version}</version>
                    </dependency>
                    <dependency>
                      <groupId>org.springframework.boot</groupId>
                      <artifactId>spring-boot-starter-data-jpa</artifactId>
                    </dependency>
                  </dependencies>
                </project>
                """);

        var result = detector.detect(new SourceCompatibilityDetectionRequest(
                tempDir,
                List.of(root("backend-java", SourceLanguage.JAVA)),
                CompatibilityProfileMode.AUTO
        ));

        var profile = result.profiles().getFirst();
        assertEquals("21", profile.effectiveVersion("java").orElseThrow());
        assertEquals("3.3.2", profile.effectiveVersion("spring-boot").orElseThrow());
        assertEquals("1.18.34", profile.effectiveVersion("lombok").orElseThrow());
        assertTrue(profile.selection("jpa").isPresent());
        assertTrue(profile.selection("spring-boot").orElseThrow().evidence().stream()
                .anyMatch(evidence -> evidence.kind() == CompatibilityEvidenceKind.BUILD_DESCRIPTOR
                        && evidence.sourceSpan().isKnown()));
        assertTrue(result.warnings().isEmpty());
    }

    @Test
    void doesNotInventJavaVersionWhenGradleHasEqualAuthorityConflict() throws Exception {
        Files.writeString(tempDir.resolve("build.gradle.kts"), """
                java {
                    toolchain { languageVersion.set(JavaLanguageVersion.of(21)) }
                    sourceCompatibility = JavaVersion.VERSION_17
                }
                """);

        var result = detector.detect(new SourceCompatibilityDetectionRequest(
                tempDir,
                List.of(root("backend-java", SourceLanguage.JAVA)),
                CompatibilityProfileMode.AUTO
        ));

        var java = result.profiles().getFirst().selection("java").orElseThrow();
        assertEquals("", java.detectedVersion());
        assertFalse(result.warnings().isEmpty());
        assertTrue(result.warnings().stream().anyMatch(warning -> warning.contains("Conflicto de autodetección")));
    }

    private SourceRoot root(String id, SourceLanguage language) {
        return new SourceRoot(id, id, tempDir, SourceRootKind.BACKEND,
                List.of(SourceLanguageVersion.flexible(language)));
    }
}
