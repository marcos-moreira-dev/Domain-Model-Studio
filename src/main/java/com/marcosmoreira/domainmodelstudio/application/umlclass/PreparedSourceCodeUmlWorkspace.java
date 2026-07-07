package com.marcosmoreira.domainmodelstudio.application.umlclass;

import com.marcosmoreira.domainmodelstudio.application.sourcecode.session.SourceRepositorySession;
import com.marcosmoreira.domainmodelstudio.domain.diagram.DiagramProject;
import java.util.Objects;

/** Proyecto UML ya preparado para publicar junto con su sesión efímera de repositorio. */
public record PreparedSourceCodeUmlWorkspace(
        DiagramProject project,
        SourceRepositorySession repositorySession
) implements AutoCloseable {

    public PreparedSourceCodeUmlWorkspace {
        project = Objects.requireNonNull(project, "project");
        repositorySession = Objects.requireNonNull(repositorySession, "repositorySession");
    }

    @Override
    public void close() {
        repositorySession.close();
    }
}
