package com.marcosmoreira.domainmodelstudio.infrastructure.pdf;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertTrue;

import com.marcosmoreira.domainmodelstudio.application.theory.TheoryGuidePdfContent;
import java.io.IOException;
import java.nio.charset.StandardCharsets;
import java.nio.file.Files;
import java.nio.file.Path;
import java.util.List;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.io.TempDir;

class TheoryGuidePdfExporterTest {

    @TempDir
    Path tempDir;

    @Test
    void exportsTheoryGuideAsPdfAndNormalizesExtension() throws IOException {
        TheoryGuidePdfContent content = new TheoryGuidePdfContent("Guía académica de prueba", List.of(
                new TheoryGuidePdfContent.Category("Fundamentos", "Resumen de fundamentos.", List.of(
                        new TheoryGuidePdfContent.Section("Casos de uso", "Resumen de la sección.", List.of(
                                new TheoryGuidePdfContent.Block("Clasificación", List.of("Estándar · OMG UML 2.5.1")),
                                new TheoryGuidePdfContent.Block("Qué es",
                                        List.of("Un caso de uso representa una meta observable."))))))));

        Path exported = new TheoryGuidePdfExporter().export(content, tempDir.resolve("guia-sin-extension"));

        assertTrue(exported.getFileName().toString().endsWith(".pdf"));
        assertTrue(Files.size(exported) > 500);
        byte[] bytes = Files.readAllBytes(exported);
        assertEquals("%PDF", new String(bytes, 0, 4, StandardCharsets.US_ASCII));
    }
}
