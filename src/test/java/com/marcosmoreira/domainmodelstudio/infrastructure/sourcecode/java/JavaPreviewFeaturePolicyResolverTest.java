package com.marcosmoreira.domainmodelstudio.infrastructure.sourcecode.java;

import static org.junit.jupiter.api.Assertions.assertFalse;
import static org.junit.jupiter.api.Assertions.assertTrue;

import com.marcosmoreira.domainmodelstudio.application.sourcecode.SourceRoot;
import com.marcosmoreira.domainmodelstudio.application.sourcecode.SourceRootKind;
import java.nio.file.Files;
import java.nio.file.Path;
import java.util.List;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.io.TempDir;

class JavaPreviewFeaturePolicyResolverTest {
    @TempDir
    Path tempDir;

    @Test
    void shouldDetectMavenEnablePreviewWithoutExecutingMaven() throws Exception {
        Files.writeString(tempDir.resolve("pom.xml"), """
                <project><build><plugins><plugin><configuration>
                  <enablePreview>true</enablePreview>
                </configuration></plugin></plugins></build></project>
                """);
        Path source = Files.createDirectories(tempDir.resolve("src/main/java"));

        var policy = new JavaPreviewFeaturePolicyResolver().resolve(root(source));

        assertTrue(policy.enabled());
        assertTrue(policy.evidence().stream().anyMatch(value -> value.contains("pom.xml")));
    }

    @Test
    void shouldDetectGradleCompilerArgumentAndIgnoreSeparatePlainProject() throws Exception {
        Path previewProject = Files.createDirectories(tempDir.resolve("preview-project"));
        Files.writeString(previewProject.resolve("build.gradle.kts"), """
                tasks.withType<JavaCompile>().configureEach {
                    options.compilerArgs.add("--enable-preview")
                }
                """);
        Path source = Files.createDirectories(previewProject.resolve("module/src/main/java"));

        assertTrue(new JavaPreviewFeaturePolicyResolver().resolve(root(source)).enabled());

        Path plain = Files.createDirectories(tempDir.resolve("plain-project/src/main/java"));
        assertFalse(new JavaPreviewFeaturePolicyResolver().resolve(root(plain)).enabled());
    }

    @Test
    void nestedModuleShouldInheritPreviewFromAncestorGradleDescriptor() throws Exception {
        Path project = Files.createDirectories(tempDir.resolve("ancestor-project"));
        Files.writeString(project.resolve("build.gradle"), """
                tasks.withType(JavaCompile).configureEach {
                    options.compilerArgs += ['--enable-preview']
                }
                """);
        Path nestedSource = Files.createDirectories(project.resolve("modules/catalog/src/main/java"));

        assertTrue(new JavaPreviewFeaturePolicyResolver().resolve(root(nestedSource)).enabled());
    }

    @Test
    void shouldIgnoreCommentedGradlePreviewArgument() throws Exception {
        Path project = Files.createDirectories(tempDir.resolve("commented"));
        Files.writeString(project.resolve("build.gradle"), "// options.compilerArgs += ['--enable-preview']\n");
        Path source = Files.createDirectories(project.resolve("src/main/java"));

        assertFalse(new JavaPreviewFeaturePolicyResolver().resolve(root(source)).enabled());
    }

    private static SourceRoot root(Path path) {
        return new SourceRoot("java", "Java", path, SourceRootKind.BACKEND, List.of());
    }
}
