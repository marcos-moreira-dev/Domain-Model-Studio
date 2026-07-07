package com.marcosmoreira.domainmodelstudio.infrastructure.sourcecode.java;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertTrue;

import com.marcosmoreira.domainmodelstudio.application.sourcecode.SourceLanguage;
import com.marcosmoreira.domainmodelstudio.application.sourcecode.SourceLanguageVersion;
import com.marcosmoreira.domainmodelstudio.application.sourcecode.SourceRoot;
import com.marcosmoreira.domainmodelstudio.application.sourcecode.SourceRootKind;
import com.marcosmoreira.domainmodelstudio.application.sourcecode.capability.SourceCodeParserCapabilityLevel;
import com.marcosmoreira.domainmodelstudio.application.sourcecode.capability.SourceCodeParserCapabilityRequest;
import java.nio.file.Files;
import java.nio.file.Path;
import java.util.List;
import javax.tools.ToolProvider;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.io.TempDir;

class JavaPreviewCapabilityIntegrationTest {
    @TempDir
    Path tempDir;

    @Test
    void shouldEnablePreviewOnlyForTheSelectedJdkReleaseAndExposeFeatureGateFindings() throws Exception {
        Files.writeString(tempDir.resolve("pom.xml"), """
                <project><build><plugins><plugin><configuration>
                  <enablePreview>true</enablePreview>
                </configuration></plugin></plugins></build></project>
                """);
        Path source = Files.createDirectories(tempDir.resolve("src/main/java"));
        int runtime = Runtime.version().feature();
        var version = SourceLanguageVersion.hinted(SourceLanguage.JAVA, Integer.toString(runtime));
        var root = new SourceRoot("java", "Java", source, SourceRootKind.BACKEND, List.of(version));
        var current = currentToolchain();
        var external = new JavaExternalToolchainParser();
        var capabilities = new JavaToolchainParserBackendCapabilities(rootIgnored -> List.of(current), external,
                ToolProvider.getSystemJavaCompiler(), runtime);

        var selection = capabilities.select(SourceCodeParserCapabilityRequest.of(
                SourceLanguage.JAVA, version, root, null));

        assertEquals(SourceCodeParserCapabilityLevel.PARTIAL, selection.capability().level());
        assertTrue(selection.capability().findings().stream().anyMatch(value -> value.contains("Preview habilitado")));
        assertTrue(capabilities.javacOptions(selection.capability(), true).contains("--enable-preview"));
    }

    @Test
    void shouldRejectPreviewOfOlderReleaseOnNewerJdk() throws Exception {
        Files.writeString(tempDir.resolve("pom.xml"), """
                <project><properties><maven.compiler.enablePreview>true</maven.compiler.enablePreview></properties></project>
                """);
        Path source = Files.createDirectories(tempDir.resolve("src/main/java"));
        int runtime = Runtime.version().feature();
        int older = Math.max(8, runtime - 1);
        var version = SourceLanguageVersion.hinted(SourceLanguage.JAVA, Integer.toString(older));
        var root = new SourceRoot("java", "Java", source, SourceRootKind.BACKEND, List.of(version));
        var current = currentToolchain();
        var external = new JavaExternalToolchainParser();
        var capabilities = new JavaToolchainParserBackendCapabilities(rootIgnored -> List.of(current), external,
                ToolProvider.getSystemJavaCompiler(), runtime);

        var selection = capabilities.select(SourceCodeParserCapabilityRequest.of(
                SourceLanguage.JAVA, version, root, null));

        assertEquals(SourceCodeParserCapabilityLevel.UNSUPPORTED, selection.capability().level());
        assertTrue(selection.capability().findings().stream().anyMatch(value -> value.contains("reactivar preview")));
    }
    private static com.marcosmoreira.domainmodelstudio.infrastructure.sourcecode.java.toolchain.JavaToolchain currentToolchain() {
        Path home = Path.of(System.getProperty("java.home")).toAbsolutePath().normalize();
        String suffix = System.getProperty("os.name", "").toLowerCase().contains("win") ? ".exe" : "";
        return new com.marcosmoreira.domainmodelstudio.infrastructure.sourcecode.java.toolchain.JavaToolchain(
                "current", home, home.resolve("bin/java" + suffix), home.resolve("bin/javac" + suffix),
                Runtime.version().feature(), System.getProperty("java.version"),
                com.marcosmoreira.domainmodelstudio.infrastructure.sourcecode.java.toolchain.JavaToolchainOrigin.CURRENT_RUNTIME,
                List.of("test"), true,
                System.getProperty("java.vendor", ""), "",
                System.getProperty("java.runtime.name", ""), System.getProperty("java.vm.name", ""), java.util.Map.of());
    }

}
