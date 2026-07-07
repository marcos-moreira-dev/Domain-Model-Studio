package com.marcosmoreira.domainmodelstudio.infrastructure.sourcecode.java.toolchain;

import static org.junit.jupiter.api.Assertions.assertTrue;

import java.nio.file.Files;
import java.nio.file.Path;
import java.time.Duration;
import java.util.HashMap;
import java.util.Map;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.io.TempDir;

class DefaultJavaToolchainLocatorTest {
    @TempDir
    Path tempDir;

    @Test
    void shouldDiscoverCurrentRuntimeJdk() {
        var locator = new DefaultJavaToolchainLocator();
        var toolchains = locator.discover(null);

        assertTrue(toolchains.stream().anyMatch(JavaToolchain::currentRuntime),
                () -> "Se esperaba java.home entre las toolchains: " + toolchains);
    }

    @Test
    void shouldReadMavenAndGradleConfiguredHomesWithoutExecutingProjectCode() throws Exception {
        Path currentHome = Path.of(System.getProperty("java.home")).toAbsolutePath().normalize();
        Path userHome = Files.createDirectories(tempDir.resolve("home"));
        Path m2 = Files.createDirectories(userHome.resolve(".m2"));
        Files.writeString(m2.resolve("toolchains.xml"), """
                <toolchains>
                  <toolchain><type>jdk</type><configuration><jdkHome>%s</jdkHome></configuration></toolchain>
                </toolchains>
                """.formatted(currentHome));
        Path project = Files.createDirectories(tempDir.resolve("project"));
        Files.writeString(project.resolve("gradle.properties"),
                "org.gradle.java.home=" + currentHome.toString().replace("\\", "\\\\") + "\n");
        Map<String, String> env = new HashMap<>();
        env.put("PATH", "");
        var locator = new DefaultJavaToolchainLocator(
                new JavaToolchainDiscoverySettings(Duration.ofSeconds(2), 16), env, userHome);

        var toolchains = locator.discover(new com.marcosmoreira.domainmodelstudio.application.sourcecode.SourceRoot(
                "root", "Root", project,
                com.marcosmoreira.domainmodelstudio.application.sourcecode.SourceRootKind.BACKEND,
                java.util.List.of()));

        assertTrue(toolchains.stream().anyMatch(toolchain -> toolchain.home().equals(currentHome)
                        && toolchain.evidence().stream().anyMatch(value -> value.contains("toolchains.xml"))),
                () -> "Se esperaba evidencia Maven: " + toolchains);
        assertTrue(toolchains.stream().anyMatch(toolchain -> toolchain.evidence().stream()
                        .anyMatch(value -> value.contains("org.gradle.java.home"))),
                () -> "Se esperaba evidencia Gradle: " + toolchains);
    }
    @Test
    void shouldPreserveMavenProvidesTokensForExactSelection() throws Exception {
        Path currentHome = Path.of(System.getProperty("java.home")).toAbsolutePath().normalize();
        Path userHome = Files.createDirectories(tempDir.resolve("token-home"));
        Path m2 = Files.createDirectories(userHome.resolve(".m2"));
        Files.writeString(m2.resolve("toolchains.xml"), """
                <toolchains>
                  <toolchain>
                    <type>jdk</type>
                    <provides><version>21</version><vendor>temurin</vendor><purpose>analysis</purpose></provides>
                    <configuration><jdkHome>%s</jdkHome></configuration>
                  </toolchain>
                </toolchains>
                """.formatted(currentHome));
        Map<String, String> env = new HashMap<>();
        env.put("PATH", "");
        var locator = new DefaultJavaToolchainLocator(
                new JavaToolchainDiscoverySettings(Duration.ofSeconds(2), 16), env, userHome);

        var toolchain = locator.discover(null).stream()
                .filter(item -> item.home().equals(currentHome))
                .findFirst().orElseThrow();

        assertTrue(toolchain.providedTokens().entrySet().containsAll(Map.of(
                "version", "21", "vendor", "temurin", "purpose", "analysis").entrySet()),
                () -> "Tokens Maven no conservados: " + toolchain.providedTokens());
    }

    @Test
    void shouldDiscoverGradleInstallationPathsAndFromEnv() throws Exception {
        Path currentHome = Path.of(System.getProperty("java.home")).toAbsolutePath().normalize();
        Path userHome = Files.createDirectories(tempDir.resolve("gradle-home"));
        Path project = Files.createDirectories(tempDir.resolve("gradle-project"));
        Files.writeString(project.resolve("gradle.properties"), """
                org.gradle.java.installations.paths=%s
                org.gradle.java.installations.fromEnv=TEAM_JDK
                """.formatted(currentHome.toString().replace("\\", "\\\\")));
        Map<String, String> env = new HashMap<>();
        env.put("PATH", "");
        env.put("TEAM_JDK", currentHome.toString());
        var locator = new DefaultJavaToolchainLocator(
                new JavaToolchainDiscoverySettings(Duration.ofSeconds(2), 16), env, userHome);

        var toolchain = locator.discover(new com.marcosmoreira.domainmodelstudio.application.sourcecode.SourceRoot(
                "root", "Root", project,
                com.marcosmoreira.domainmodelstudio.application.sourcecode.SourceRootKind.BACKEND,
                java.util.List.of())).stream()
                .filter(item -> item.home().equals(currentHome))
                .findFirst().orElseThrow();

        assertTrue(toolchain.evidence().stream().anyMatch(value -> value.contains("installations.paths")));
        assertTrue(toolchain.evidence().stream().anyMatch(value -> value.contains("fromEnv=TEAM_JDK")));
        assertTrue(toolchain.selectionToken("env").filter("TEAM_JDK"::equals).isPresent());
    }

}
