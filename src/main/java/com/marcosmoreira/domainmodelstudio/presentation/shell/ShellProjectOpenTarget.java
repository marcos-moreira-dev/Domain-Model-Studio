package com.marcosmoreira.domainmodelstudio.presentation.shell;

import com.marcosmoreira.domainmodelstudio.domain.catalog.DiagramTypeDescriptor;
import com.marcosmoreira.domainmodelstudio.domain.diagram.DiagramProject;
import java.nio.file.Path;
import java.util.Objects;

/** Adaptador de apertura usado por creación y apertura de proyectos. */
final class ShellProjectOpenTarget implements ProjectCreationCoordinator.ProjectOpenTarget {
    @FunctionalInterface
    interface ProjectOpener {
        void open(DiagramProject project, String statusLabel, boolean dirty, Path projectFile);
    }

    @FunctionalInterface
    interface PlaceholderOpener {
        void open(
                DiagramProject project,
                DiagramTypeDescriptor descriptor,
                boolean dirty,
                String statusLabel,
                Path projectFile
        );
    }

    private final ProjectOpener projectOpener;
    private final PlaceholderOpener placeholderOpener;

    ShellProjectOpenTarget(ProjectOpener projectOpener, PlaceholderOpener placeholderOpener) {
        this.projectOpener = Objects.requireNonNull(projectOpener, "projectOpener");
        this.placeholderOpener = Objects.requireNonNull(placeholderOpener, "placeholderOpener");
    }

    @Override
    public void openProject(DiagramProject project, String statusLabel, boolean dirty, Path projectFile) {
        projectOpener.open(project, statusLabel, dirty, projectFile);
    }

    @Override
    public void openPlaceholder(
            DiagramProject project,
            DiagramTypeDescriptor descriptor,
            boolean dirty,
            String statusLabel,
            Path projectFile
    ) {
        placeholderOpener.open(project, descriptor, dirty, statusLabel, projectFile);
    }
}
