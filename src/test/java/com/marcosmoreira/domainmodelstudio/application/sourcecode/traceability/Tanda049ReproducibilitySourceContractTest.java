package com.marcosmoreira.domainmodelstudio.application.sourcecode.traceability;

import static org.junit.jupiter.api.Assertions.assertFalse;
import static org.junit.jupiter.api.Assertions.assertTrue;

import java.nio.file.Files;
import java.nio.file.Path;
import org.junit.jupiter.api.Test;

class Tanda049ReproducibilitySourceContractTest {
    @Test
    void parserShouldAttachManifestAfterNormalizationAndBootstrapShouldWireSha256Factory() throws Exception {
        String parser = Files.readString(Path.of(
                "src/main/java/com/marcosmoreira/domainmodelstudio/application/sourcecode/SourceCodeProjectParserUseCase.java"));
        String bootstrap = Files.readString(Path.of(
                "src/main/java/com/marcosmoreira/domainmodelstudio/bootstrap/ApplicationServicesFactory.java"));
        String manifest = Files.readString(Path.of(
                "src/main/java/com/marcosmoreira/domainmodelstudio/application/sourcecode/traceability/SourceCodeReproducibilityManifest.java"));

        assertTrue(parser.contains("ParsedCodeProject normalized = normalizer.normalize(raw)"));
        assertTrue(parser.contains("reproducibilityManifestFactory.create"));
        assertTrue(parser.indexOf("normalizer.normalize(raw)") < parser.indexOf("reproducibilityManifestFactory.create"));
        assertTrue(bootstrap.contains("new Sha256SourceCodeReproducibilityManifestFactory()"));
        assertFalse(manifest.contains("Instant.now"));
        assertFalse(manifest.contains("System.currentTimeMillis"));
    }
}
