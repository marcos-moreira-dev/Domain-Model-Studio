package com.marcosmoreira.domainmodelstudio.infrastructure.pdf;

import com.marcosmoreira.domainmodelstudio.application.export.ExportTargetPathPolicy;
import com.marcosmoreira.domainmodelstudio.application.theory.ExportTheoryGuidePdfUseCase;
import com.marcosmoreira.domainmodelstudio.application.theory.TheoryGuidePdfContent;
import java.io.IOException;
import java.nio.file.Path;
import java.util.Objects;

/** Publica la guía académica integrada como PDF de lectura, sección por sección. */
public final class TheoryGuidePdfExporter implements ExportTheoryGuidePdfUseCase {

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
        document.title(content.title());
        for (TheoryGuidePdfContent.Category category : content.categories()) {
            document.heading(category.title());
            document.paragraph(category.summary());
            for (TheoryGuidePdfContent.Section section : category.sections()) {
                document.heading(section.title());
                document.paragraph(section.summary());
                for (TheoryGuidePdfContent.Block block : section.blocks()) {
                    if (!block.title().isBlank()) {
                        document.paragraph(block.title());
                    }
                    for (String line : block.lines()) {
                        document.bullet(line);
                    }
                }
                document.gap(8.0);
            }
        }
        document.writeTo(destination);
        return destination;
    }
}
