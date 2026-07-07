package com.marcosmoreira.domainmodelstudio.application.sourcecode.refresh;

import com.marcosmoreira.domainmodelstudio.application.sourcecode.incremental.SourceWorkspaceChangeSet;
import com.marcosmoreira.domainmodelstudio.application.sourcecode.incremental.SourceWorkspaceManifestDiffer;
import com.marcosmoreira.domainmodelstudio.application.sourcecode.session.SourceRepositorySession;
import com.marcosmoreira.domainmodelstudio.application.umlclass.GenerateUmlClassDiagramFromSourceCodeUseCase;
import com.marcosmoreira.domainmodelstudio.application.umlclass.SourceCodeUmlGenerationOutcome;
import com.marcosmoreira.domainmodelstudio.application.visual.VisualLayoutService;
import com.marcosmoreira.domainmodelstudio.domain.diagram.DiagramProject;
import com.marcosmoreira.domainmodelstudio.domain.umlclass.UmlClassDiagramDocument;
import java.util.Objects;

/** Refresca explícitamente un UML desde su repositorio y conserva el layout por IDs estables. */
public final class RefreshSourceRepositoryFromCodeUseCase {
    private final SourceRepositoryRegenerationPort regenerationPort;
    private final SourceCodeUmlSemanticDiffer semanticDiffer;
    private final VisualLayoutService visualLayoutService;
    private final SourceWorkspaceManifestDiffer workspaceDiffer = new SourceWorkspaceManifestDiffer();

    public RefreshSourceRepositoryFromCodeUseCase(
            GenerateUmlClassDiagramFromSourceCodeUseCase generator,
            VisualLayoutService visualLayoutService
    ) {
        this(Objects.requireNonNull(generator, "generator")::generateDetailed,
                new SourceCodeUmlSemanticDiffer(), visualLayoutService);
    }

    public RefreshSourceRepositoryFromCodeUseCase(
            SourceRepositoryRegenerationPort regenerationPort,
            SourceCodeUmlSemanticDiffer semanticDiffer,
            VisualLayoutService visualLayoutService
    ) {
        this.regenerationPort = Objects.requireNonNull(regenerationPort, "regenerationPort");
        this.semanticDiffer = semanticDiffer == null ? new SourceCodeUmlSemanticDiffer() : semanticDiffer;
        this.visualLayoutService = visualLayoutService == null ? new VisualLayoutService() : visualLayoutService;
    }

    public SourceRepositoryRefreshResult refresh(
            DiagramProject currentProject,
            SourceRepositorySession repositorySession
    ) {
        Objects.requireNonNull(currentProject, "currentProject");
        Objects.requireNonNull(repositorySession, "repositorySession");
        UmlClassDiagramDocument previous = currentProject.umlClassDiagram()
                .orElseThrow(() -> new IllegalArgumentException("El proyecto activo no contiene UML Clases."));

        var previousManifest = repositorySession.workspaceManifest();
        SourceCodeUmlGenerationOutcome regenerated = regenerationPort.regenerate(repositorySession.importRequest());
        SourceWorkspaceChangeSet workspaceChanges = workspaceDiffer.compare(
                previousManifest, regenerated.parseOutcome().workspaceManifest());
        SourceCodeSemanticDiff diff = semanticDiffer.compare(previous, regenerated.document());
        DiagramProject updatedProject = currentProject;
        if (diff.hasChanges()) {
            updatedProject = currentProject.withUmlClassDiagram(regenerated.document());
            updatedProject = visualLayoutService.ensureVisualLayout(updatedProject);
        }
        return new SourceRepositoryRefreshResult(
                updatedProject, diff, regenerated.parseOutcome(), workspaceChanges);
    }
}
