package com.marcosmoreira.domainmodelstudio.presentation.exportable;

import com.marcosmoreira.domainmodelstudio.application.export.UmlClassVisualExportRequest;
import com.marcosmoreira.domainmodelstudio.application.export.UmlClassVisualExportSnapshot;
import java.io.IOException;
import java.nio.file.Path;
import java.util.List;

/** Puente de presentación para preparar y rasterizar proyecciones UML explícitas. */
public interface UmlClassVisualExportProvider {
    List<UmlClassExportModuleOption> moduleOptions();
    boolean hasSelection();
    UmlClassVisualExportSnapshot prepare(UmlClassVisualExportRequest request);
    void exportPng(UmlClassVisualExportSnapshot snapshot, Path targetFile) throws IOException;
}
