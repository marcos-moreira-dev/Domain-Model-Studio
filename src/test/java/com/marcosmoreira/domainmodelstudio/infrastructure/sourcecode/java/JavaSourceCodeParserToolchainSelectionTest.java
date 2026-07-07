package com.marcosmoreira.domainmodelstudio.infrastructure.sourcecode.java;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertTrue;

import com.marcosmoreira.domainmodelstudio.application.sourcecode.SourceCodeParseRequest;
import com.marcosmoreira.domainmodelstudio.application.sourcecode.SourceFileCandidate;
import com.marcosmoreira.domainmodelstudio.application.sourcecode.SourceLanguage;
import com.marcosmoreira.domainmodelstudio.application.sourcecode.SourceLanguageVersion;
import com.marcosmoreira.domainmodelstudio.application.sourcecode.SourceRoot;
import com.marcosmoreira.domainmodelstudio.application.sourcecode.SourceRootKind;
import java.nio.file.Files;
import java.nio.file.Path;
import java.util.List;
import javax.tools.ToolProvider;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.io.TempDir;

class JavaSourceCodeParserToolchainSelectionTest {
    @TempDir
    Path tempDir;

    @Test
    void shouldUseExternalToolchainEndToEndWhenItIsTheOnlyBackend() throws Exception {
        var external = JavaExternalToolchainParserIntegrationTest.currentToolchain(false);
        var externalParser = new JavaExternalToolchainParser();
        var capabilities = new JavaToolchainParserBackendCapabilities(root -> List.of(external), externalParser,
                ToolProvider.getSystemJavaCompiler(), Runtime.version().feature());
        var parser = new JavaSourceCodeParserAdapter(capabilities, externalParser);
        Path source = Files.writeString(tempDir.resolve("Cliente.java"),
                "package demo; public final class Cliente { private String id; }\n");
        var version = SourceLanguageVersion.hinted(SourceLanguage.JAVA,
                Integer.toString(Math.min(Runtime.version().feature(), 21)));
        var root = new SourceRoot("backend", "Backend", tempDir, SourceRootKind.BACKEND, List.of(version));
        var request = new SourceCodeParseRequest(root, version,
                List.of(new SourceFileCandidate(source, Path.of("Cliente.java"), SourceLanguage.JAVA, root.id())));

        var result = parser.parse(request);

        assertEquals(1, result.types().size());
        assertEquals("demo.Cliente", result.types().getFirst().qualifiedName());
        assertTrue(result.warnings().isEmpty(), () -> "Warnings inesperados: " + result.warnings());
    }
}
