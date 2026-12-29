package com.marcosmoreira.domainmodelstudio.application.services;

import com.marcosmoreira.domainmodelstudio.application.batchexport.ExportOpenProjectsForClientUseCase;
import com.marcosmoreira.domainmodelstudio.application.datadictionary.ExportDataDictionaryMarkdownUseCase;
import com.marcosmoreira.domainmodelstudio.application.datadictionary.ExportDataDictionaryPdfUseCase;
import com.marcosmoreira.domainmodelstudio.application.export.ExportMarkdownUseCase;
import com.marcosmoreira.domainmodelstudio.application.export.ExportPdfUseCase;
import com.marcosmoreira.domainmodelstudio.application.export.ExportSvgUseCase;
import com.marcosmoreira.domainmodelstudio.application.export.ExportUmlClassVisualSnapshotSvgUseCase;
import com.marcosmoreira.domainmodelstudio.application.theory.ExportTheoryGuidePdfUseCase;
import java.util.Objects;

/**
 * Fachada de casos de uso de salida/exportación.
 *
 * <p>Los coordinadores de presentación deben depender de esta familia para no
 * acoplarse a toda la fachada de aplicación.</p>
 */
public final class ExportApplicationServices {

    private final ExportSvgUseCase exportSvgUseCase;
    private final ExportUmlClassVisualSnapshotSvgUseCase exportUmlClassVisualSnapshotSvgUseCase;
    private final ExportMarkdownUseCase exportMarkdownUseCase;
    private final ExportPdfUseCase exportPdfUseCase;
    private final ExportDataDictionaryPdfUseCase exportDataDictionaryPdfUseCase;
    private final ExportDataDictionaryMarkdownUseCase exportDataDictionaryMarkdownUseCase;
    private final ExportOpenProjectsForClientUseCase exportOpenProjectsForClientUseCase;
    private final ExportTheoryGuidePdfUseCase exportTheoryGuidePdfUseCase;

    public ExportApplicationServices(
            ExportSvgUseCase exportSvgUseCase,
            ExportUmlClassVisualSnapshotSvgUseCase exportUmlClassVisualSnapshotSvgUseCase,
            ExportMarkdownUseCase exportMarkdownUseCase,
            ExportPdfUseCase exportPdfUseCase,
            ExportDataDictionaryPdfUseCase exportDataDictionaryPdfUseCase,
            ExportDataDictionaryMarkdownUseCase exportDataDictionaryMarkdownUseCase,
            ExportOpenProjectsForClientUseCase exportOpenProjectsForClientUseCase,
            ExportTheoryGuidePdfUseCase exportTheoryGuidePdfUseCase
    ) {
        this.exportSvgUseCase = Objects.requireNonNull(exportSvgUseCase, "exportSvgUseCase");
        this.exportUmlClassVisualSnapshotSvgUseCase = Objects.requireNonNull(
                exportUmlClassVisualSnapshotSvgUseCase, "exportUmlClassVisualSnapshotSvgUseCase");
        this.exportMarkdownUseCase = Objects.requireNonNull(exportMarkdownUseCase, "exportMarkdownUseCase");
        this.exportPdfUseCase = Objects.requireNonNull(exportPdfUseCase, "exportPdfUseCase");
        this.exportDataDictionaryPdfUseCase = Objects.requireNonNull(
                exportDataDictionaryPdfUseCase, "exportDataDictionaryPdfUseCase");
        this.exportDataDictionaryMarkdownUseCase = Objects.requireNonNull(
                exportDataDictionaryMarkdownUseCase, "exportDataDictionaryMarkdownUseCase");
        this.exportOpenProjectsForClientUseCase = Objects.requireNonNull(
                exportOpenProjectsForClientUseCase, "exportOpenProjectsForClientUseCase");
        this.exportTheoryGuidePdfUseCase = Objects.requireNonNull(
                exportTheoryGuidePdfUseCase, "exportTheoryGuidePdfUseCase");
    }

    public ExportSvgUseCase exportSvgUseCase() {
        return exportSvgUseCase;
    }

    public ExportUmlClassVisualSnapshotSvgUseCase exportUmlClassVisualSnapshotSvgUseCase() {
        return exportUmlClassVisualSnapshotSvgUseCase;
    }

    public ExportMarkdownUseCase exportMarkdownUseCase() {
        return exportMarkdownUseCase;
    }

    public ExportPdfUseCase exportPdfUseCase() {
        return exportPdfUseCase;
    }

    public ExportDataDictionaryPdfUseCase exportDataDictionaryPdfUseCase() {
        return exportDataDictionaryPdfUseCase;
    }

    public ExportDataDictionaryMarkdownUseCase exportDataDictionaryMarkdownUseCase() {
        return exportDataDictionaryMarkdownUseCase;
    }

    public ExportOpenProjectsForClientUseCase exportOpenProjectsForClientUseCase() {
        return exportOpenProjectsForClientUseCase;
    }

    public ExportTheoryGuidePdfUseCase exportTheoryGuidePdfUseCase() {
        return exportTheoryGuidePdfUseCase;
    }
}
