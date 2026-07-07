package com.marcosmoreira.domainmodelstudio.presentation.umlclass;

import com.marcosmoreira.domainmodelstudio.application.export.UmlClassVisualExportSnapshot;
import java.io.IOException;
import java.nio.file.Path;

/** Acción PNG sobre un snapshot visual ya congelado. */
@FunctionalInterface
public interface UmlClassSnapshotPngExportAction {
    void export(UmlClassVisualExportSnapshot snapshot, Path targetFile) throws IOException;
}
