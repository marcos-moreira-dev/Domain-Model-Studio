package com.marcosmoreira.domainmodelstudio.application.umlclass;

import com.marcosmoreira.domainmodelstudio.application.sourcecode.SourceCodeImportProgress;
import com.marcosmoreira.domainmodelstudio.application.sourcecode.SourceCodeImportProgressObserver;
import com.marcosmoreira.domainmodelstudio.application.sourcecode.SourceCodeImportRequest;
import com.marcosmoreira.domainmodelstudio.application.sourcecode.SourceCodeImportStage;
import com.marcosmoreira.domainmodelstudio.application.sourcecode.session.SourceRepositorySession;
import com.marcosmoreira.domainmodelstudio.application.visual.DefaultVisualLayoutGenerator;
import com.marcosmoreira.domainmodelstudio.application.visual.UmlClassLayoutPolicy;
import com.marcosmoreira.domainmodelstudio.application.visual.VisualLayoutService;
import com.marcosmoreira.domainmodelstudio.application.visual.VisualLayoutSpecificationFactory;
import com.marcosmoreira.domainmodelstudio.domain.catalog.DiagramTypeId;
import com.marcosmoreira.domainmodelstudio.domain.diagram.DiagramProject;
import java.nio.file.Path;
import java.util.Locale;
import java.util.Objects;
import java.util.concurrent.CancellationException;

/**
 * Prepara fuera de JavaFX el proyecto, la sesión residente y el layout inicial de UML desde código.
 */
public final class SourceCodeUmlWorkspacePreparer {
    private final UmlSourceImportRenderProfilePolicy renderProfilePolicy = new UmlSourceImportRenderProfilePolicy();

    public PreparedSourceCodeUmlWorkspace prepare(
            SourceCodeImportRequest request,
            SourceCodeUmlGenerationOutcome outcome,
            SourceCodeImportProgressObserver progressObserver
    ) {
        Objects.requireNonNull(request, "request");
        Objects.requireNonNull(outcome, "outcome");
        SourceCodeImportProgressObserver progress = progressObserver == null
                ? SourceCodeImportProgressObserver.NONE
                : progressObserver;
        checkCancelled();

        DiagramProject project = DiagramProject.blank(
                projectIdFor(request.projectRoot()),
                outcome.document().projectName(),
                DiagramTypeId.UML_CLASS).withUmlClassDiagram(outcome.document());
        SourceRepositorySession session = SourceRepositorySession.open(request, outcome.parseOutcome());
        try {
            progress.onProgress(SourceCodeImportProgress.at(
                    SourceCodeImportStage.CALCULATING_LAYOUT,
                    "Calculando layout inicial fuera del hilo JavaFX."));
            UmlSourceImportRenderProfile profile = renderProfilePolicy.recommend(outcome.document()).profile();
            VisualLayoutService layoutService = new VisualLayoutService(
                    new VisualLayoutSpecificationFactory(new UmlClassLayoutPolicy(profile)),
                    new DefaultVisualLayoutGenerator());
            DiagramProject prepared = layoutService.ensureVisualLayout(project);
            checkCancelled();
            progress.onProgress(SourceCodeImportProgress.at(
                    SourceCodeImportStage.PREPARING_SEMANTIC_PROJECTION,
                    "Preparando el proyecto para la vista semántica inicial."));
            return new PreparedSourceCodeUmlWorkspace(prepared, session);
        } catch (RuntimeException | Error failure) {
            session.close();
            throw failure;
        }
    }

    private static String projectIdFor(Path sourceDirectory) {
        String name = sourceDirectory.getFileName() == null ? "codigo-fuente" : sourceDirectory.getFileName().toString();
        String normalized = name.strip().toLowerCase(Locale.ROOT).replaceAll("[^a-z0-9]+", "-");
        normalized = normalized.replaceAll("^-+|-+$", "");
        return (normalized.isBlank() ? "codigo-fuente" : normalized) + "-uml-codigo";
    }

    private static void checkCancelled() {
        if (Thread.currentThread().isInterrupted()) {
            throw new CancellationException("Preparación UML cancelada.");
        }
    }
}
