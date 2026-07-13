package com.marcosmoreira.domainmodelstudio.presentation.interactivecanvas;

import com.marcosmoreira.domainmodelstudio.application.visual.VisualLayoutService;
import com.marcosmoreira.domainmodelstudio.domain.diagram.DiagramElementId;
import com.marcosmoreira.domainmodelstudio.domain.diagram.DiagramProject;
import java.util.Collection;
import java.util.Objects;
import java.util.Set;
import java.util.function.Consumer;

/** Confirma un movimiento múltiple con una sola sustitución de proyecto y notificación. */
public final class CanvasAtomicNodeMoveSupport {
    private CanvasAtomicNodeMoveSupport() { }

    public static void move(
            DiagramProject project,
            Collection<DiagramElementId> layoutIds,
            double deltaX,
            double deltaY,
            VisualLayoutService layoutService,
            Consumer<DiagramProject> projectSink,
            Runnable changeNotifier,
            Consumer<String> statusConsumer,
            String singularStatus,
            String pluralStatus,
            String failurePrefix
    ) {
        Objects.requireNonNull(project, "project");
        Objects.requireNonNull(layoutService, "layoutService");
        Objects.requireNonNull(projectSink, "projectSink");
        Objects.requireNonNull(changeNotifier, "changeNotifier");
        Objects.requireNonNull(statusConsumer, "statusConsumer");
        Set<DiagramElementId> ids = layoutIds == null ? Set.of() : Set.copyOf(layoutIds);
        if (ids.isEmpty()) return;
        try {
            projectSink.accept(layoutService.moveNodesBy(project, ids, deltaX, deltaY));
            changeNotifier.run();
            statusConsumer.accept(ids.size() == 1 ? singularStatus : pluralStatus);
        } catch (IllegalArgumentException exception) {
            statusConsumer.accept(failurePrefix + exception.getMessage());
        }
    }
}
