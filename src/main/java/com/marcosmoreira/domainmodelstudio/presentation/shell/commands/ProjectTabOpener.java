package com.marcosmoreira.domainmodelstudio.presentation.shell.commands;

import com.marcosmoreira.domainmodelstudio.application.sourcecode.session.SourceRepositorySession;
import com.marcosmoreira.domainmodelstudio.domain.diagram.DiagramProject;
import java.nio.file.Path;

/** Abre un proyecto en una nueva pestaña del shell. */
@FunctionalInterface
public interface ProjectTabOpener {

    void openProjectInNewTab(DiagramProject project, String statusLabel, boolean dirty);

    /** Abre un proyecto importado desde Markdown y conserva la ruta fuente para reescribirla al guardar. */
    default void openMarkdownProjectInNewTab(
            DiagramProject project,
            String statusLabel,
            boolean dirty,
            Path sourceMarkdownFile
    ) {
        openProjectInNewTab(project, statusLabel, dirty);
    }

    /** Abre un UML originado en código y conserva su sesión efímera de repositorio. */
    default void openSourceProjectInNewTab(
            DiagramProject project,
            String statusLabel,
            boolean dirty,
            SourceRepositorySession sourceRepositorySession
    ) {
        try {
            openProjectInNewTab(project, statusLabel, dirty);
        } finally {
            if (sourceRepositorySession != null) {
                sourceRepositorySession.close();
            }
        }
    }
}
