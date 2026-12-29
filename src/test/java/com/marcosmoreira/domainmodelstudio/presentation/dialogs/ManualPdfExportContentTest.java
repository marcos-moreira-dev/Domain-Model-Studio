package com.marcosmoreira.domainmodelstudio.presentation.dialogs;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertTrue;

import com.marcosmoreira.domainmodelstudio.application.theory.TheoryGuidePdfContent;
import com.marcosmoreira.domainmodelstudio.infrastructure.pdf.TheoryGuidePdfExporter;
import java.io.IOException;
import java.nio.charset.StandardCharsets;
import java.nio.file.Files;
import java.nio.file.Path;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.io.TempDir;

class ManualPdfExportContentTest {

    @TempDir
    Path tempDir;

    @Test
    void mapsEveryManualCategoryAndSectionIncludingClassification() {
        TheoryGuidePdfContent content = ManualPdfExportController.content();

        assertEquals(ManualContent.categories().size(), content.categories().size());
        int expectedSections = ManualContent.categories().stream()
                .mapToInt(category -> category.sections().size()).sum();
        int actualSections = content.categories().stream()
                .mapToInt(category -> category.sections().size()).sum();
        assertEquals(expectedSections, actualSections);
        assertTrue(content.categories().stream()
                .flatMap(category -> category.sections().stream())
                .flatMap(section -> section.blocks().stream())
                .anyMatch(block -> "Clasificación".equals(block.title())));
    }

    @Test
    void realGuideExportsToAPdfFile() throws IOException {
        Path exported = new TheoryGuidePdfExporter().export(ManualPdfExportController.content(),
                tempDir.resolve("guia-academica"));

        assertTrue(exported.getFileName().toString().endsWith(".pdf"));
        assertTrue(Files.size(exported) > 1000);
        String raw = new String(Files.readAllBytes(exported), StandardCharsets.ISO_8859_1);
        assertTrue(raw.contains("ndice"), "El PDF debe incluir el índice");
        assertTrue(!raw.contains("PARAGRAPH::"), "El PDF no debe filtrar marcas internas PARAGRAPH::");
        assertTrue(!raw.contains("LIST::"), "El PDF no debe filtrar marcas internas LIST::");
    }
}
