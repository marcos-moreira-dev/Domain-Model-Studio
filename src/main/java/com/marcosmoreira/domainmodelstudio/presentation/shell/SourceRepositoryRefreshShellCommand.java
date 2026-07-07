package com.marcosmoreira.domainmodelstudio.presentation.shell;

import com.marcosmoreira.domainmodelstudio.application.sourcecode.refresh.RefreshSourceRepositoryFromCodeUseCase;
import com.marcosmoreira.domainmodelstudio.application.sourcecode.refresh.SourceRepositoryRefreshResult;
import com.marcosmoreira.domainmodelstudio.application.sourcecode.session.SourceRepositorySession;
import com.marcosmoreira.domainmodelstudio.application.umlclass.GenerateUmlClassDiagramFromSourceCodeUseCase;
import com.marcosmoreira.domainmodelstudio.application.visual.VisualLayoutService;
import com.marcosmoreira.domainmodelstudio.domain.diagram.DiagramProject;
import java.util.Objects;
import java.util.function.Predicate;
import java.util.function.Supplier;

/** Orquesta el refresco manual del repositorio asociado a la pestaña UML activa. */
final class SourceRepositoryRefreshShellCommand {
    private final MainShellState shellState;
    private final Supplier<ProjectSession> activeSessionSupplier;
    private final Predicate<DiagramProject> replaceActiveProject;
    private final RefreshSourceRepositoryFromCodeUseCase refreshUseCase;

    SourceRepositoryRefreshShellCommand(
            MainShellState shellState,
            Supplier<ProjectSession> activeSessionSupplier,
            Predicate<DiagramProject> replaceActiveProject,
            GenerateUmlClassDiagramFromSourceCodeUseCase generator
    ) {
        this.shellState = Objects.requireNonNull(shellState, "shellState");
        this.activeSessionSupplier = Objects.requireNonNull(activeSessionSupplier, "activeSessionSupplier");
        this.replaceActiveProject = Objects.requireNonNull(replaceActiveProject, "replaceActiveProject");
        this.refreshUseCase = new RefreshSourceRepositoryFromCodeUseCase(
                Objects.requireNonNull(generator, "generator"), new VisualLayoutService());
    }

    void execute() {
        ProjectSession session = activeSessionSupplier.get();
        if (session == null || session.isPlaceholder()) {
            shellState.updateStatus("No hay un proyecto UML activo para refrescar.");
            return;
        }
        SourceRepositorySession repositorySession = session.sourceRepositorySession().orElse(null);
        if (repositorySession == null || !repositorySession.isOpen()) {
            shellState.updateStatus("El UML activo no tiene una sesión de repositorio asociada.");
            return;
        }
        try {
            SourceRepositoryRefreshResult result = refreshUseCase.refresh(session.project, repositorySession);
            if (!result.semanticDiff().hasChanges()) {
                repositorySession.replaceParseOutcome(result.parseOutcome());
                shellState.updateStatus("Repositorio releído: no hay cambios semánticos en el UML.");
                return;
            }
            DiagramProject previousProject = session.project;
            if (!replaceActiveProject.test(result.updatedProject())) {
                shellState.updateStatus("El UML refrescado no pudo reemplazar el editor activo.");
                return;
            }
            repositorySession.replaceParseOutcome(result.parseOutcome());
            session.rememberEditTransition(previousProject, result.updatedProject());
            session.project = result.updatedProject();
            session.dirty = true;
            shellState.updateProjectTab(session.tabId, session.title(), true);
            shellState.showProjectState(result.updatedProject(), "UML refrescado desde código");
            shellState.markDirty();
            shellState.updateStatus("UML refrescado: " + result.semanticDiff().summary() + ".");
        } catch (RuntimeException exception) {
            String message = exception.getMessage() == null ? exception.getClass().getSimpleName() : exception.getMessage();
            shellState.updateStatus("No se pudo refrescar el UML desde código: " + message);
        }
    }
}
