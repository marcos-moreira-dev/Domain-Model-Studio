package com.marcosmoreira.domainmodelstudio.presentation.shell;

import com.marcosmoreira.domainmodelstudio.application.sourcecode.session.SourceRepositorySession;
import com.marcosmoreira.domainmodelstudio.domain.diagram.DiagramProject;
import com.marcosmoreira.domainmodelstudio.presentation.shell.commands.ProjectTabOpener;
import java.util.Objects;

/** Adaptador pequeño entre la importación y la apertura real de pestañas del shell. */
final class ShellProjectTabOpener implements ProjectTabOpener {
    @FunctionalInterface
    interface ProjectOpener {
        void open(DiagramProject project, String statusLabel, boolean dirty);
    }

    @FunctionalInterface
    interface SourceProjectOpener {
        void open(
                DiagramProject project,
                String statusLabel,
                boolean dirty,
                SourceRepositorySession sourceRepositorySession
        );
    }

    private final ProjectOpener projectOpener;
    private final SourceProjectOpener sourceProjectOpener;

    ShellProjectTabOpener(ProjectOpener projectOpener, SourceProjectOpener sourceProjectOpener) {
        this.projectOpener = Objects.requireNonNull(projectOpener, "projectOpener");
        this.sourceProjectOpener = Objects.requireNonNull(sourceProjectOpener, "sourceProjectOpener");
    }

    @Override
    public void openProjectInNewTab(DiagramProject project, String statusLabel, boolean dirty) {
        projectOpener.open(project, statusLabel, dirty);
    }

    @Override
    public void openSourceProjectInNewTab(
            DiagramProject project,
            String statusLabel,
            boolean dirty,
            SourceRepositorySession sourceRepositorySession
    ) {
        sourceProjectOpener.open(project, statusLabel, dirty, sourceRepositorySession);
    }
}
