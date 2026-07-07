package com.marcosmoreira.domainmodelstudio.presentation.umlclass;

import com.marcosmoreira.domainmodelstudio.application.export.UmlClassVisualExportRequest;
import com.marcosmoreira.domainmodelstudio.application.export.UmlClassVisualExportSnapshot;
import com.marcosmoreira.domainmodelstudio.domain.diagram.DiagramProject;
import com.marcosmoreira.domainmodelstudio.domain.umlclass.UmlClassDiagramDocument;
import com.marcosmoreira.domainmodelstudio.domain.umlclass.UmlClassDiagramView;
import java.io.IOException;
import java.nio.file.Path;
import java.util.Objects;

/** Coordina snapshot WYSIWYG y alcance visual sin inflar el ViewModel UML principal. */
final class UmlClassVisualExportController {

    private final UmlClassVisualExportSnapshotBuilder snapshotBuilder = new UmlClassVisualExportSnapshotBuilder();
    private UmlClassSnapshotPngExportAction pngExportAction = (snapshot, targetFile) -> {
        throw new IllegalStateException("UML Clases todavía no tiene exportador PNG de snapshot registrado.");
    };

    void registerPngExportAction(UmlClassSnapshotPngExportAction action) {
        if (action != null) {
            pngExportAction = action;
        }
    }

    UmlClassVisualExportSnapshot prepareSnapshot(
            UmlClassDiagramViewModel viewModel,
            UmlClassVisualExportRequest request
    ) {
        return snapshotBuilder.build(viewModel, request);
    }

    void exportSnapshotAsPng(
            UmlClassVisualExportSnapshot snapshot,
            Path targetFile,
            UmlClassDiagramLayoutCoordinator layoutCoordinator,
            UmlClassRuntimeMemorySnapshot memorySnapshot
    ) throws IOException {
        Objects.requireNonNull(snapshot, "snapshot");
        layoutCoordinator.ensureSnapshotPngExportAllowed(snapshot.preview(), memorySnapshot);
        pngExportAction.export(snapshot, targetFile);
    }

    DiagramProject currentVisualExportProject(
            DiagramProject currentProject,
            UmlClassDiagramDocument currentDocument,
            UmlClassDiagramFilterEngine filterEngine,
            UmlClassDiagramFilterState filterState,
            UmlClassSearchIndex searchIndex,
            UmlClassDiagramLayoutCoordinator layoutCoordinator,
            UmlClassVisualExportScopeBuilder exportScopeBuilder,
            UmlClassDiagramView selectedView
    ) {
        if (currentProject == null || currentDocument == null) {
            return currentProject;
        }
        UmlClassDiagramFilterResult filtered = filterEngine.apply(currentDocument, filterState, searchIndex);
        layoutCoordinator.prepareVisibleLayout(filtered);
        return currentProject.withUmlClassDiagram(exportScopeBuilder.build(currentDocument, selectedView, filtered));
    }
}
