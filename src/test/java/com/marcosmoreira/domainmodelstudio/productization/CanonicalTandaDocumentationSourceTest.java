package com.marcosmoreira.domainmodelstudio.productization;

import static org.junit.jupiter.api.Assertions.assertFalse;
import static org.junit.jupiter.api.Assertions.assertTrue;

import java.io.IOException;
import java.nio.charset.StandardCharsets;
import java.nio.file.Files;
import java.nio.file.Path;
import java.util.ArrayList;
import java.util.List;
import java.util.Locale;
import java.util.stream.Stream;
import org.junit.jupiter.api.Test;

/** Protege la carpeta única de documentación por tandas. */
class CanonicalTandaDocumentationSourceTest {

    private static final Path DOCS = Path.of("docs");
    private static final Path TANDAS = DOCS.resolve("tandas");

    @Test
    void everyLivingTandaMarkdownMustStayInCanonicalFolder() throws IOException {
        List<Path> misplaced = new ArrayList<>();
        try (Stream<Path> paths = Files.walk(DOCS)) {
            paths.filter(Files::isRegularFile)
                    .filter(path -> path.toString().endsWith(".md"))
                    .filter(CanonicalTandaDocumentationSourceTest::looksLikeTandaDocument)
                    .filter(path -> !path.normalize().startsWith(TANDAS))
                    .forEach(misplaced::add);
        }

        assertTrue(misplaced.isEmpty(),
                () -> "Toda tanda viva debe estar en docs/tandas: " + misplaced);
    }

    @Test
    void noLegacyTandaDirectoryShouldReappearOutsideCanonicalFolder() throws IOException {
        List<Path> misplacedDirectories = new ArrayList<>();
        try (Stream<Path> paths = Files.walk(DOCS)) {
            paths.filter(Files::isDirectory)
                    .filter(path -> !path.equals(DOCS))
                    .filter(path -> !path.normalize().startsWith(TANDAS))
                    .filter(path -> path.getFileName().toString().toLowerCase(Locale.ROOT).contains("tanda"))
                    .forEach(misplacedDirectories::add);
        }

        assertTrue(misplacedDirectories.isEmpty(),
                () -> "No deben reaparecer carpetas de tanda fuera de docs/tandas: " + misplacedDirectories);
    }

    @Test
    void canonicalIndexMustCoverImplementedAndPendingRoadmap() throws IOException {
        assertTrue(Files.isDirectory(TANDAS));
        Path index = TANDAS.resolve("README.md");
        String content = Files.readString(index, StandardCharsets.UTF_8);

        assertTrue(content.contains("Tanda 056") || content.contains("| 056 |"));
        assertTrue(content.contains("Tanda 066") || content.contains("| 066 |"));
        assertTrue(content.contains("Tanda 067") || content.contains("| 067 |"));
        assertTrue(content.contains("Tanda 076") || content.contains("| 076 |"));
        assertTrue(content.contains("única carpeta viva"));

        assertTrue(Files.exists(TANDAS.resolve("TANDAS_056_060_CODIGO_UML_SESIONES_REFRESCO.md")));
        assertTrue(Files.exists(TANDAS.resolve("TANDAS_061_066_GUI_LAYOUT_EXPORTACION_REGRESION.md")));
        assertTrue(Files.exists(TANDAS.resolve("TANDAS_067_071_ROADMAP_INTERACCION_ZOOM_LAYOUT.md")));
        assertTrue(Files.exists(TANDAS.resolve("TANDAS_072_076_ROADMAP_ROUTING_EXPORTACION_VIRTUALIZACION_QA.md")));
        assertTrue(Files.exists(TANDAS.resolve("CONTRATOS_TRANSVERSALES_Y_DEUDA_ABIERTA.md")));
    }

    @Test
    void livingDocumentationLimitStillHoldsAfterConsolidation() throws IOException {
        long markdownCount;
        try (Stream<Path> paths = Files.walk(DOCS)) {
            markdownCount = paths.filter(path -> path.toString().endsWith(".md")).count();
        }
        assertTrue(markdownCount <= 260,
                () -> "La consolidación no debe inflar la documentación viva: " + markdownCount);
        assertFalse(Files.exists(DOCS.resolve("historico")));
    }

    private static boolean looksLikeTandaDocument(Path path) {
        String filename = path.getFileName().toString().toLowerCase(Locale.ROOT);
        return filename.contains("tanda") || filename.contains("plan_tandas");
    }
}
