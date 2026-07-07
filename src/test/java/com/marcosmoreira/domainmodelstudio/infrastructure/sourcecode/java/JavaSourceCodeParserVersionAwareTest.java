package com.marcosmoreira.domainmodelstudio.infrastructure.sourcecode.java;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertFalse;
import static org.junit.jupiter.api.Assertions.assertTrue;

import com.marcosmoreira.domainmodelstudio.application.sourcecode.SourceCodeParseRequest;
import com.marcosmoreira.domainmodelstudio.application.sourcecode.SourceFileCandidate;
import com.marcosmoreira.domainmodelstudio.application.sourcecode.SourceLanguage;
import com.marcosmoreira.domainmodelstudio.application.sourcecode.SourceLanguageVersion;
import com.marcosmoreira.domainmodelstudio.application.sourcecode.SourceRoot;
import com.marcosmoreira.domainmodelstudio.application.sourcecode.SourceRootKind;
import com.marcosmoreira.domainmodelstudio.application.sourcecode.capability.SourceCodeParserCapabilityLevel;
import java.nio.file.Files;
import java.nio.file.Path;
import java.util.List;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.io.TempDir;

class JavaSourceCodeParserVersionAwareTest {
    private final JavaSourceCodeParserAdapter parser = new JavaSourceCodeParserAdapter();

    @TempDir
    Path tempDir;

    @Test
    void shouldDeclareAndEnforceSupportedJavaRelease() {
        var capability = parser.capabilityFor(SourceLanguage.JAVA,
                SourceLanguageVersion.hinted(SourceLanguage.JAVA, "1.8"));

        assertEquals(SourceCodeParserCapabilityLevel.FULL, capability.level());
        assertEquals("8", capability.effectiveVersion());
        assertTrue(capability.syntaxVersionEnforced());
    }

    @Test
    void shouldRejectReleaseNewerThanAvailableToolchainWhenOnlyCurrentJdkIsExposed() {
        int future = Runtime.version().feature() + 1;
        var requested = SourceLanguageVersion.hinted(SourceLanguage.JAVA, Integer.toString(future));
        var current = JavaExternalToolchainParserIntegrationTest.currentToolchain(true);
        var externalParser = new JavaExternalToolchainParser();
        var capabilities = new JavaToolchainParserBackendCapabilities(root -> List.of(current), externalParser,
                javax.tools.ToolProvider.getSystemJavaCompiler(), Runtime.version().feature());
        var isolatedParser = new JavaSourceCodeParserAdapter(capabilities, externalParser);
        var capability = isolatedParser.capabilityFor(SourceLanguage.JAVA, requested);

        assertEquals(SourceCodeParserCapabilityLevel.UNSUPPORTED, capability.level());
        assertFalse(isolatedParser.supports(SourceLanguage.JAVA, requested));
    }

    @Test
    void parseShouldApplyReleaseAndSurfaceSyntaxDiagnostic() throws Exception {
        Path source = Files.writeString(tempDir.resolve("Pedido.java"), "public record Pedido(String id) {}\n");
        SourceLanguageVersion java8 = SourceLanguageVersion.hinted(SourceLanguage.JAVA, "8");
        SourceRoot root = new SourceRoot("java", "Java", tempDir, SourceRootKind.BACKEND, List.of(java8));
        SourceFileCandidate file = new SourceFileCandidate(source, Path.of("Pedido.java"), SourceLanguage.JAVA, root.id());

        var result = parser.parse(new SourceCodeParseRequest(root, java8, List.of(file)));

        assertTrue(result.warnings().stream().anyMatch(warning -> warning.startsWith("Java parser:")),
                () -> "Se esperaba diagnóstico de sintaxis Java 8: " + result.warnings());
    }
}
