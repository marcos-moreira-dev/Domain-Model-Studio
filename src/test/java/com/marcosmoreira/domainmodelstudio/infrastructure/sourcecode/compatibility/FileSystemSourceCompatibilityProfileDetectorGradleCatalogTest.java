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

class FileSystemSourceCompatibilityProfileDetectorGradleCatalogTest {
    private final FileSystemSourceCompatibilityProfileDetector detector = new FileSystemSourceCompatibilityProfileDetector();

    @TempDir
    Path tempDir;

    @Test
    void resolvesOnlyCatalogAliasesActuallyUsedByModuleBuild() throws Exception {
        Path backend = Files.createDirectories(tempDir.resolve("backend"));
        Path gradle = Files.createDirectories(tempDir.resolve("gradle"));
        Files.writeString(gradle.resolve("libs.versions.toml"), """
                [versions]
                java = "21"
                springBoot = "3.3.2"
                lombok = "1.18.34"
                jpa = "3.1.0"
                unused = "99.0.0"

                [plugins]
                spring-boot = { id = "org.springframework.boot", version.ref = "springBoot" }

                [libraries]
                lombok = { module = "org.projectlombok:lombok", version.ref = "lombok" }
                jakarta-persistence = { group = "jakarta.persistence", name = "jakarta.persistence-api", version.ref = "jpa" }
                unused-library = { module = "com.example:unused", version.ref = "unused" }
                """);
        Files.writeString(backend.resolve("build.gradle.kts"), """
                plugins {
                    alias(libs.plugins.spring.boot)
                }
                java {
                    toolchain {
                        languageVersion.set(JavaLanguageVersion.of(libs.versions.java.get().toInt()))
                    }
                }
                dependencies {
                    compileOnly(libs.lombok)
                    implementation(libs.jakarta.persistence)
                }
                """);

        var result = detector.detect(new SourceCompatibilityDetectionRequest(
                tempDir,
                List.of(root(backend)),
                CompatibilityProfileMode.AUTO
        ));

        var profile = result.profiles().getFirst();
        assertEquals("21", profile.effectiveVersion("java").orElseThrow());
        assertEquals("3.3.2", profile.effectiveVersion("spring-boot").orElseThrow());
        assertEquals("1.18.34", profile.effectiveVersion("lombok").orElseThrow());
        assertEquals("3.1.0", profile.effectiveVersion("jpa").orElseThrow());
        assertTrue(profile.selection("spring-boot").orElseThrow().evidence().stream()
                .anyMatch(evidence -> evidence.kind() == CompatibilityEvidenceKind.BUILD_CATALOG));
        assertTrue(profile.selection("lombok").orElseThrow().evidence().stream()
                .anyMatch(evidence -> evidence.kind() == CompatibilityEvidenceKind.BUILD_DESCRIPTOR));
        assertTrue(result.warnings().isEmpty());
    }

    private SourceRoot root(Path path) {
        return new SourceRoot("backend-java", "backend", path, SourceRootKind.BACKEND,
                List.of(SourceLanguageVersion.flexible(SourceLanguage.JAVA)));
    }
}
