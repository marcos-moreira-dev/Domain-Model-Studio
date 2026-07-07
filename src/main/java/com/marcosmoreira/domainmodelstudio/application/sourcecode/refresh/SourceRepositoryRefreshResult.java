package com.marcosmoreira.domainmodelstudio.application.sourcecode.refresh;

import com.marcosmoreira.domainmodelstudio.application.sourcecode.SourceCodeParseOutcome;
import com.marcosmoreira.domainmodelstudio.application.sourcecode.incremental.SourceWorkspaceChangeSet;
import com.marcosmoreira.domainmodelstudio.domain.diagram.DiagramProject;

/** Resultado atómico de un refresco manual/incremental de código hacia UML. */
public record SourceRepositoryRefreshResult(
        DiagramProject updatedProject,
        SourceCodeSemanticDiff semanticDiff,
        SourceCodeParseOutcome parseOutcome,
        SourceWorkspaceChangeSet workspaceChanges
) {
    public SourceRepositoryRefreshResult {
        if (updatedProject == null || semanticDiff == null || parseOutcome == null) {
            throw new IllegalArgumentException("El resultado de refresco debe estar completo.");
        }
        workspaceChanges = workspaceChanges == null
                ? SourceWorkspaceChangeSet.unavailable()
                : workspaceChanges;
    }

    public SourceRepositoryRefreshResult(
            DiagramProject updatedProject,
            SourceCodeSemanticDiff semanticDiff,
            SourceCodeParseOutcome parseOutcome
    ) {
        this(updatedProject, semanticDiff, parseOutcome, SourceWorkspaceChangeSet.unavailable());
    }
}
