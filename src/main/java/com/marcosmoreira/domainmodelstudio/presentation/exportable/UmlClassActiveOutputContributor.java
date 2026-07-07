package com.marcosmoreira.domainmodelstudio.presentation.exportable;

import com.marcosmoreira.domainmodelstudio.domain.catalog.DiagramTypeId;
import com.marcosmoreira.domainmodelstudio.domain.diagram.DiagramProject;
import com.marcosmoreira.domainmodelstudio.domain.umlclass.UmlClassDiagramDocument;
import com.marcosmoreira.domainmodelstudio.presentation.umlclass.UmlClassDiagramViewModel;
import java.util.Objects;
import java.util.Optional;
import java.util.Set;
import java.util.List;

/** Salida exportable de UML Clases, respetando la vista visual activa. */
final class UmlClassActiveOutputContributor implements ActiveOutputContributor {

    private final UmlClassDiagramViewModel viewModel;

    UmlClassActiveOutputContributor(UmlClassDiagramViewModel viewModel) {
        this.viewModel = Objects.requireNonNull(viewModel, "viewModel");
    }

    @Override
    public boolean supports(DiagramTypeId diagramTypeId) {
        return DiagramTypeId.UML_CLASS.equals(diagramTypeId);
    }

    @Override
    public Optional<ExportableOutput> resolve(
            DiagramProject activeProject,
            ProjectExportFormatPolicy exportFormatPolicy
    ) {
        if (!viewModel.active()) {
            return Optional.empty();
        }
        DiagramProject project = viewModel.currentProject();
        UmlClassDiagramDocument document = viewModel.currentDocument();
        if (!ActiveOutputContributorSupport.sameActiveProject(project, activeProject) || document == null) {
            return Optional.empty();
        }
        Set<ExportFormat> formats = exportFormatPolicy.formatsForUmlClass(project, true);
        if (formats.isEmpty()) {
            return Optional.empty();
        }
        ExportableOutputDescriptor descriptor = ExportableOutputDescriptor.visualDiagram(
                DiagramTypeId.UML_CLASS,
                project.metadata().title(),
                project.metadata().id() + "_uml_clases",
                formats);
        UmlClassVisualExportProvider provider = new UmlClassVisualExportProvider() {
            @Override
            public List<UmlClassExportModuleOption> moduleOptions() {
                return document.modules().stream()
                        .map(module -> new UmlClassExportModuleOption(module.id(), module.displayName()))
                        .toList();
            }

            @Override
            public boolean hasSelection() {
                return viewModel.selectedModuleProperty().get() != null
                        || viewModel.selectedClassProperty().get() != null
                        || viewModel.selectedRelationProperty().get() != null;
            }

            @Override
            public com.marcosmoreira.domainmodelstudio.application.export.UmlClassVisualExportSnapshot prepare(
                    com.marcosmoreira.domainmodelstudio.application.export.UmlClassVisualExportRequest request
            ) {
                return viewModel.prepareVisualExportSnapshot(request);
            }

            @Override
            public void exportPng(
                    com.marcosmoreira.domainmodelstudio.application.export.UmlClassVisualExportSnapshot snapshot,
                    java.nio.file.Path targetFile
            ) throws java.io.IOException {
                viewModel.exportVisualSnapshotAsPng(snapshot, targetFile);
            }
        };
        return Optional.of(ExportableOutput.visualScopedUml(
                descriptor,
                project,
                viewModel.currentVisualExportProject(),
                viewModel::exportVisualAsPng,
                provider));
    }
}
