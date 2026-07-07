package com.marcosmoreira.domainmodelstudio.infrastructure.sourcecode.java;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertTrue;

import com.marcosmoreira.domainmodelstudio.application.sourcecode.SourceCodeParseRequest;
import com.marcosmoreira.domainmodelstudio.application.sourcecode.SourceFileCandidate;
import com.marcosmoreira.domainmodelstudio.application.sourcecode.SourceLanguage;
import com.marcosmoreira.domainmodelstudio.application.sourcecode.SourceLanguageVersion;
import com.marcosmoreira.domainmodelstudio.application.sourcecode.SourceRoot;
import com.marcosmoreira.domainmodelstudio.application.sourcecode.SourceRootKind;
import com.marcosmoreira.domainmodelstudio.application.sourcecode.capability.SourceCodeParserBackendDescriptor;
import com.marcosmoreira.domainmodelstudio.application.sourcecode.capability.SourceCodeParserCapability;
import com.marcosmoreira.domainmodelstudio.application.sourcecode.capability.SourceCodeParserCapabilityLevel;
import com.marcosmoreira.domainmodelstudio.infrastructure.sourcecode.java.toolchain.JavaToolchain;
import com.marcosmoreira.domainmodelstudio.infrastructure.sourcecode.java.toolchain.JavaToolchainOrigin;
import java.nio.file.Files;
import java.nio.file.Path;
import java.util.List;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.io.TempDir;

class JavaExternalToolchainParserIntegrationTest {
    @TempDir
    Path tempDir;

    @Test
    void shouldParseWithRealExternalJavacWorkerAndPreserveRichModel() throws Exception {
        Path source = Files.writeString(tempDir.resolve("Pedido.java"), """
                package demo;
                @Deprecated
                public record Pedido(String id) {
                    public String etiqueta() { return id; }
                }
                """);
        SourceLanguageVersion version = SourceLanguageVersion.hinted(SourceLanguage.JAVA,
                Integer.toString(Runtime.version().feature()));
        SourceRoot root = new SourceRoot("java", "Java", tempDir, SourceRootKind.BACKEND, List.of(version));
        var request = new SourceCodeParseRequest(root, version,
                List.of(new SourceFileCandidate(source, Path.of("Pedido.java"), SourceLanguage.JAVA, root.id())));
        JavaToolchain toolchain = currentToolchain(false);
        var capability = new SourceCodeParserCapability(
                new SourceCodeParserBackendDescriptor("test-external", "External", version.versionHint(),
                        System.getProperty("java.version"), SourceLanguage.JAVA),
                version, SourceCodeParserCapabilityLevel.FULL, version.versionHint(), true, List.of());

        var result = new JavaExternalToolchainParser().parse(toolchain, request, capability);

        assertEquals(1, result.types().size());
        assertEquals("demo.Pedido", result.types().getFirst().qualifiedName());
        assertTrue(result.types().getFirst().hasAnnotation("Deprecated"));
        assertTrue(result.types().getFirst().members().stream().anyMatch(member -> member.name().equals("etiqueta")));
    }

    static JavaToolchain currentToolchain(boolean current) {
        Path home = Path.of(System.getProperty("java.home")).toAbsolutePath().normalize();
        String suffix = System.getProperty("os.name", "").toLowerCase().contains("win") ? ".exe" : "";
        return new JavaToolchain("test-current-" + current, home, home.resolve("bin/java" + suffix),
                home.resolve("bin/javac" + suffix), Runtime.version().feature(), System.getProperty("java.version"),
                JavaToolchainOrigin.EXPLICIT_CONFIGURATION, List.of("test"), current);
    }
}
