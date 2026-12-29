package com.marcosmoreira.domainmodelstudio.presentation.shell;

import com.marcosmoreira.domainmodelstudio.application.sourcecode.session.SourceRepositorySession;
import com.marcosmoreira.domainmodelstudio.domain.diagram.DiagramProject;
import com.marcosmoreira.domainmodelstudio.presentation.shell.commands.ProjectTabOpener;
import java.nio.file.Path;
import java.util.Objects;
import java.util.function.BiConsumer;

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
    private final ProjectSessionCoordinator sessionCoordinator;
    private final MainShellState shellState;
    private final BiConsumer<ProjectSession, String> sessionActivator;

    ShellProjectTabOpener(ProjectOpener projectOpener, SourceProjectOpener sourceProjectOpener) {
        this(projectOpener, sourceProjectOpener, null, null, null);
    }

    ShellProjectTabOpener(
            ProjectOpener projectOpener,
            SourceProjectOpener sourceProjectOpener,
            ProjectSessionCoordinator sessionCoordinator,
            MainShellState shellState,
            BiConsumer<ProjectSession, String> sessionActivator
    ) {
        this.projectOpener = Objects.requireNonNull(projectOpener, "projectOpener");
        this.sourceProjectOpener = Objects.requireNonNull(sourceProjectOpener, "sourceProjectOpener");
        this.sessionCoordinator = sessionCoordinator;
        this.shellState = shellState;
        this.sessionActivator = sessionActivator;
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

    @Override
    public void openMarkdownProjectInNewTab(
            DiagramProject project,
            String statusLabel,
            boolean dirty,
            Path sourceMarkdownFile
    ) {
        if (sessionCoordinator == null || shellState == null || sessionActivator == null) {
            projectOpener.open(project, statusLabel, dirty);
            return;
        }
        ProjectSession session = sessionCoordinator.createMarkdownProjectSession(project, dirty, sourceMarkdownFile);
        shellState.addProjectTab(session.tabId, project.metadata().title(), dirty, project.metadata().diagramTypeId());
        sessionActivator.accept(session, statusLabel);
    }
}
