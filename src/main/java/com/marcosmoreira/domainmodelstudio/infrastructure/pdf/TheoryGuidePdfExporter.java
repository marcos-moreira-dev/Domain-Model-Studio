package com.marcosmoreira.domainmodelstudio.infrastructure.pdf;

import com.marcosmoreira.domainmodelstudio.application.export.ExportTargetPathPolicy;
import com.marcosmoreira.domainmodelstudio.application.theory.ExportTheoryGuidePdfUseCase;
import com.marcosmoreira.domainmodelstudio.application.theory.TheoryGuidePdfContent;
import java.io.IOException;
import java.io.InputStream;
import java.nio.file.Files;
import java.nio.file.Path;
import java.nio.file.StandardCopyOption;
import java.util.ArrayList;
import java.util.List;
import java.util.Objects;

/**
 * Publica la guía académica integrada como PDF de lectura: portada con logo,
 * índice clicable, secciones limpias y figuras didácticas.
 */
public final class TheoryGuidePdfExporter implements ExportTheoryGuidePdfUseCase {

    private static final String LOGO_RESOURCE = "/branding/domain-model-studio-icon.png";
    private static final double IMAGE_MAX_WIDTH = 430.0;
    private static final double FIGURE_MAX_HEIGHT = 250.0;

    private final ExportTargetPathPolicy targetPathPolicy;

    public TheoryGuidePdfExporter() {
        this(new ExportTargetPathPolicy());
    }

    TheoryGuidePdfExporter(ExportTargetPathPolicy targetPathPolicy) {
        this.targetPathPolicy = Objects.requireNonNull(targetPathPolicy, "targetPathPolicy");
    }

    @Override
    public Path export(TheoryGuidePdfContent content, Path destinationFile) throws IOException {
        Objects.requireNonNull(content, "content");
        Objects.requireNonNull(destinationFile, "destinationFile");
        Path destination = targetPathPolicy.ensurePdfExtension(destinationFile).toAbsolutePath().normalize();
        SimplePdfDocument document = new SimplePdfDocument(content.title());
        writeCover(document, content);
        writeIndex(document, content);
        document.pageBreak();
        writeBody(document, content);
        document.writeTo(destination);
        return destination;
    }

    private static void writeCover(SimplePdfDocument document, TheoryGuidePdfContent content) throws IOException {
        Path logo = copyLogo();
        try {
            if (logo != null) {
                document.image(logo, 84.0, 84.0);
            }
        } finally {
            deleteQuietly(logo);
        }
        document.title(content.title());
        document.paragraph("Referencia académica de diagramas. Teoría, notación, ejemplos, casos especiales "
                + "y errores comunes para las herramientas de modelado de Domain Model Studio.");
        document.small("Documento de lectura generado desde la Guía académica integrada.");
        int sectionCount = content.categories().stream().mapToInt(category -> category.sections().size()).sum();
        document.small(content.categories().size() + " categorías · " + sectionCount + " temas · "
                + countFigures(content) + " figuras didácticas");
    }

    private static void writeIndex(SimplePdfDocument document, TheoryGuidePdfContent content) {
        document.pageBreak();
        document.heading("Índice");
        List<PdfIndexEntry> entries = new ArrayList<>();
        for (int categoryIndex = 0; categoryIndex < content.categories().size(); categoryIndex++) {
            TheoryGuidePdfContent.Category category = content.categories().get(categoryIndex);
            entries.add(PdfIndexEntry.linked(category.title(), categoryDestination(categoryIndex), 0));
            for (int sectionIndex = 0; sectionIndex < category.sections().size(); sectionIndex++) {
                entries.add(PdfIndexEntry.linked(category.sections().get(sectionIndex).title(),
                        sectionDestination(categoryIndex, sectionIndex), 1));
            }
        }
        document.linkedIndex(entries);
    }

    private static void writeBody(SimplePdfDocument document, TheoryGuidePdfContent content) {
        for (int categoryIndex = 0; categoryIndex < content.categories().size(); categoryIndex++) {
            TheoryGuidePdfContent.Category category = content.categories().get(categoryIndex);
            document.heading(category.title(), categoryDestination(categoryIndex));
            document.paragraph(category.summary());
            for (int sectionIndex = 0; sectionIndex < category.sections().size(); sectionIndex++) {
                TheoryGuidePdfContent.Section section = category.sections().get(sectionIndex);
                document.heading(section.title(), sectionDestination(categoryIndex, sectionIndex));
                document.paragraph(section.summary());
                for (TheoryGuidePdfContent.Block block : section.blocks()) {
                    if (!block.title().isBlank()) {
                        document.heading(block.title());
                    }
                    for (String line : block.lines()) {
                        writeTheoryLine(document, line);
                    }
                    for (TheoryGuidePdfContent.Figure figure : block.figures()) {
                        document.image(figure.imagePath(), IMAGE_MAX_WIDTH, FIGURE_MAX_HEIGHT);
                    }
                    document.gap(6.0);
                }
                document.gap(10.0);
            }
        }
    }

    private static void writeTheoryLine(SimplePdfDocument document, String rawLine) {
        String line = rawLine == null ? "" : rawLine.strip();
        if (line.isEmpty()) {
            return;
        }
        boolean bullet = line.startsWith("LIST::");
        String content;
        if (line.startsWith("LIST::")) {
            content = line.substring("LIST::".length()).strip();
        } else if (line.startsWith("PARAGRAPH::")) {
            content = line.substring("PARAGRAPH::".length()).strip();
        } else if (line.startsWith("SUBHEADING::") || line.startsWith("EXAMPLE::")) {
            content = line.substring(line.indexOf("::") + 2).strip();
        } else {
            content = line.replaceFirst("^#{2,6}\\s+", "");
        }
        if (content.startsWith("- ") || content.startsWith("* ") || content.startsWith("• ")) {
            bullet = true;
            content = content.substring(2).strip();
        }
        content = content.replace("`", "").replace("**", "").replace("__", "").strip();
        if (bullet) {
            document.bullet(content);
        } else {
            document.paragraph(content);
        }
    }

    private static String categoryDestination(int categoryIndex) {
        return "guia-categoria-" + categoryIndex;
    }

    private static String sectionDestination(int categoryIndex, int sectionIndex) {
        return "guia-categoria-" + categoryIndex + "-seccion-" + sectionIndex;
    }

    private static int countFigures(TheoryGuidePdfContent content) {
        return content.categories().stream()
                .flatMap(category -> category.sections().stream())
                .flatMap(section -> section.blocks().stream())
                .mapToInt(block -> block.figures().size())
                .sum();
    }

    private static Path copyLogo() throws IOException {
        try (InputStream stream = TheoryGuidePdfExporter.class.getResourceAsStream(LOGO_RESOURCE)) {
            if (stream == null) {
                return null;
            }
            Path temporary = Files.createTempFile("dms-guia-logo-", ".png");
            Files.copy(stream, temporary, StandardCopyOption.REPLACE_EXISTING);
            return temporary;
        }
    }

    private static void deleteQuietly(Path path) {
        if (path == null) {
            return;
        }
        try {
            Files.deleteIfExists(path);
        } catch (IOException ignored) {
            // Un logo temporal que no se puede borrar no debe romper la exportación.
        }
    }
}
