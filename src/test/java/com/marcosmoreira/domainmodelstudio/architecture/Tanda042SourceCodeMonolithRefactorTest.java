package com.marcosmoreira.domainmodelstudio.architecture;

import static org.junit.jupiter.api.Assertions.assertTrue;

import java.nio.file.Files;
import java.nio.file.Path;
import java.util.List;
import org.junit.jupiter.api.Test;

class Tanda042SourceCodeMonolithRefactorTest {
    private static final int REVIEW_LIMIT = 450;
    private static final List<Path> SOURCE_CODE_AREAS = List.of(
            Path.of("src/main/java/com/marcosmoreira/domainmodelstudio/infrastructure/sourcecode/compatibility"),
            Path.of("src/main/java/com/marcosmoreira/domainmodelstudio/infrastructure/sourcecode/java"),
            Path.of("src/main/java/com/marcosmoreira/domainmodelstudio/infrastructure/sourcecode/typescript"));

    @Test
    void sourceCodeDetectorAndExtractorFilesShouldRemainHumanReviewable() throws Exception {
        for (Path root : SOURCE_CODE_AREAS) {
            try (var files = Files.walk(root)) {
                for (Path file : files.filter(path -> path.toString().endsWith(".java")).toList()) {
                    long lines;
                    try (var content = Files.lines(file)) {
                        lines = content.count();
                    }
                    assertTrue(lines <= REVIEW_LIMIT,
                            () -> file + " tiene " + lines + " líneas; límite: " + REVIEW_LIMIT);
                }
            }
        }
    }

    @Test
    void compatibilityFacadeShouldDelegatePerEcosystemInsteadOfOwningAllParsers() throws Exception {
        String facade = Files.readString(Path.of(
                "src/main/java/com/marcosmoreira/domainmodelstudio/infrastructure/sourcecode/compatibility/"
                        + "FileSystemSourceCompatibilityProfileDetector.java"));
        assertTrue(facade.contains("JavaCompatibilityEvidenceDetector.detectJava"));
        assertTrue(facade.contains("TypeScriptCompatibilityEvidenceDetector.detectTypeScript"));
        assertTrue(facade.contains("PythonCompatibilityEvidenceDetector.detectPython"));
        assertTrue(Files.isRegularFile(Path.of(
                "src/main/java/com/marcosmoreira/domainmodelstudio/infrastructure/sourcecode/compatibility/"
                        + "JavaCompatibilityEvidenceDetector.java")));
        assertTrue(Files.isRegularFile(Path.of(
                "src/main/java/com/marcosmoreira/domainmodelstudio/infrastructure/sourcecode/compatibility/"
                        + "TypeScriptCompatibilityEvidenceDetector.java")));
        assertTrue(Files.isRegularFile(Path.of(
                "src/main/java/com/marcosmoreira/domainmodelstudio/infrastructure/sourcecode/compatibility/"
                        + "PythonCompatibilityEvidenceDetector.java")));
    }
}
