package com.marcosmoreira.domainmodelstudio.infrastructure.sourcecode.java.toolchain;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertFalse;
import static org.junit.jupiter.api.Assertions.assertTrue;

import com.marcosmoreira.domainmodelstudio.application.sourcecode.SourceRoot;
import com.marcosmoreira.domainmodelstudio.application.sourcecode.SourceRootKind;
import java.nio.file.Files;
import java.nio.file.Path;
import java.util.List;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.io.TempDir;

class DefaultJavaToolchainRequirementResolverTest {
    @TempDir
    Path tempDir;

    @Test
    void shouldResolveMavenStandardToolchainWithInheritedPropertyAndOpaqueTokens() throws Exception {
        Path parent = Files.createDirectories(tempDir.resolve("parent"));
        Files.writeString(parent.resolve("pom.xml"), """
                <project>
                  <modelVersion>4.0.0</modelVersion>
                  <groupId>demo</groupId><artifactId>parent</artifactId><version>1</version>
                  <properties><jdk.range>[17,21]</jdk.range></properties>
                </project>
                """);
        Path child = Files.createDirectories(parent.resolve("child/src/main/java"));
        Files.writeString(parent.resolve("child/pom.xml"), """
                <project>
                  <modelVersion>4.0.0</modelVersion>
                  <parent><groupId>demo</groupId><artifactId>parent</artifactId><version>1</version></parent>
                  <artifactId>child</artifactId>
                  <build><plugins><plugin>
                    <artifactId>maven-toolchains-plugin</artifactId>
                    <executions><execution><goals><goal>toolchain</goal></goals>
                      <configuration><toolchains><jdk>
                        <version>${jdk.range}</version><vendor>temurin</vendor><purpose>analysis</purpose>
                      </jdk></toolchains></configuration>
                    </execution></executions>
                  </plugin></plugins></build>
                </project>
                """);

        var resolution = new DefaultJavaToolchainRequirementResolver().resolve(root(child));
        var requirement = resolution.requirementOptional().orElseThrow();

        assertEquals(JavaToolchainRequirementOrigin.MAVEN_STANDARD_TOOLCHAIN, requirement.origin());
        assertEquals("[17,21]", requirement.versionConstraint());
        assertEquals("temurin", requirement.exactTokens().get("vendor"));
        assertEquals("analysis", requirement.exactTokens().get("purpose"));
        assertTrue(resolution.warnings().isEmpty());
    }

    @Test
    void shouldPreferExplicitMavenSelectGoalOverFallbackProperties() throws Exception {
        Path project = Files.createDirectories(tempDir.resolve("select/src"));
        Files.writeString(tempDir.resolve("select/pom.xml"), """
                <project>
                  <modelVersion>4.0.0</modelVersion>
                  <properties><toolchain.jdk.version>17</toolchain.jdk.version></properties>
                  <build><plugins><plugin>
                    <artifactId>maven-toolchains-plugin</artifactId>
                    <executions><execution><goals><goal>select-jdk-toolchain</goal></goals>
                      <configuration>
                        <version>[21,22)</version><vendor>Microsoft</vendor>
                        <comparator>version,vendor</comparator><useJdk>Never</useJdk>
                      </configuration>
                    </execution></executions>
                  </plugin></plugins></build>
                </project>
                """);

        var requirement = new DefaultJavaToolchainRequirementResolver().resolve(root(project))
                .requirementOptional().orElseThrow();

        assertEquals(JavaToolchainRequirementOrigin.MAVEN_SELECT_JDK_TOOLCHAIN, requirement.origin());
        assertEquals("[21,22)", requirement.versionConstraint());
        assertEquals("Microsoft", requirement.vendorConstraint());
        assertEquals(List.of("version", "vendor"), requirement.selectionComparators());
        assertEquals("Never", requirement.currentRuntimeMode());
    }

    @Test
    void shouldResolveGradleLanguageVendorAndImplementationWithoutExecutingBuild() throws Exception {
        Path source = Files.createDirectories(tempDir.resolve("gradle/src/main/java"));
        Files.writeString(tempDir.resolve("gradle/build.gradle.kts"), """
                java {
                    toolchain {
                        languageVersion.set(JavaLanguageVersion.of(21))
                        vendor.set(JvmVendorSpec.ADOPTIUM)
                        implementation.set(JvmImplementation.J9)
                    }
                }
                """);

        var requirement = new DefaultJavaToolchainRequirementResolver().resolve(root(source))
                .requirementOptional().orElseThrow();

        assertEquals(JavaToolchainRequirementOrigin.GRADLE_JAVA_TOOLCHAIN, requirement.origin());
        assertEquals("21", requirement.versionConstraint());
        assertEquals("known:ADOPTIUM", requirement.vendorConstraint());
        assertEquals("J9", requirement.implementationConstraint());
    }


    @Test
    void shouldNotPromoteMavenPluginManagementToActiveRequirement() throws Exception {
        Path source = Files.createDirectories(tempDir.resolve("managed/src/main/java"));
        Files.writeString(tempDir.resolve("managed/pom.xml"), """
                <project><modelVersion>4.0.0</modelVersion><build><pluginManagement><plugins><plugin>
                  <artifactId>maven-toolchains-plugin</artifactId>
                  <configuration><toolchains><jdk><version>25</version></jdk></toolchains></configuration>
                </plugin></plugins></pluginManagement></build></project>
                """);

        var resolution = new DefaultJavaToolchainRequirementResolver().resolve(root(source));

        assertTrue(resolution.requirementOptional().isEmpty());
    }

    @Test
    void shouldIgnoreCommentedGradleToolchainDeclarations() throws Exception {
        Path source = Files.createDirectories(tempDir.resolve("commented/src/main/java"));
        Files.writeString(tempDir.resolve("commented/build.gradle.kts"), """
                // java { toolchain { languageVersion.set(JavaLanguageVersion.of(25)) } }
                /*
                java {
                    toolchain {
                        languageVersion.set(JavaLanguageVersion.of(21))
                        vendor.set(JvmVendorSpec.MICROSOFT)
                    }
                }
                */
                plugins { java }
                """);

        var resolution = new DefaultJavaToolchainRequirementResolver().resolve(root(source));

        assertTrue(resolution.requirementOptional().isEmpty());
    }

    @Test
    void shouldNotChooseArbitrarilyWhenMavenAndGradleDisagree() throws Exception {
        Path source = Files.createDirectories(tempDir.resolve("mixed/src"));
        Files.writeString(tempDir.resolve("mixed/pom.xml"), """
                <project><modelVersion>4.0.0</modelVersion><build><plugins><plugin>
                  <artifactId>maven-toolchains-plugin</artifactId>
                  <configuration><toolchains><jdk><version>17</version></jdk></toolchains></configuration>
                </plugin></plugins></build></project>
                """);
        Files.writeString(tempDir.resolve("mixed/build.gradle"), """
                java { toolchain { languageVersion = JavaLanguageVersion.of(21) } }
                """);

        var resolution = new DefaultJavaToolchainRequirementResolver().resolve(root(source));

        assertTrue(resolution.requirementOptional().isEmpty());
        assertFalse(resolution.warnings().isEmpty());
        assertTrue(resolution.warnings().stream().anyMatch(value -> value.contains("no elige uno arbitrariamente")));
    }

    private static SourceRoot root(Path path) {
        return new SourceRoot("root", "Root", path, SourceRootKind.BACKEND, List.of());
    }
}
