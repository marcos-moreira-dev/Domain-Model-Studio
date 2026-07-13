package com.marcosmoreira.domainmodelstudio.presentation.logicalbusinessgraph;

import com.marcosmoreira.domainmodelstudio.application.visual.VisualLayoutService;
import com.marcosmoreira.domainmodelstudio.domain.diagram.DiagramElementId;
import com.marcosmoreira.domainmodelstudio.domain.diagram.DiagramProject;
import java.util.Objects;
import java.util.Optional;
import java.util.function.BooleanSupplier;
import java.util.function.Consumer;
import java.util.function.Supplier;

/** Encapsula la persistencia de puntos intermedios manuales del grafo lógico. */
final class LogicalBusinessGraphBendPointEditor {
    private final VisualLayoutService layouts;
    private final Supplier<DiagramProject> currentProject;
    private final Consumer<DiagramProject> updateProject;
    private final Runnable notifyChanged;
    private final BooleanSupplier active;
    private final Consumer<String> status;

    LogicalBusinessGraphBendPointEditor(VisualLayoutService layouts, Supplier<DiagramProject> currentProject,
                                        Consumer<DiagramProject> updateProject, Runnable notifyChanged,
                                        BooleanSupplier active, Consumer<String> status) {
        this.layouts = Objects.requireNonNull(layouts);
        this.currentProject = Objects.requireNonNull(currentProject);
        this.updateProject = Objects.requireNonNull(updateProject);
        this.notifyChanged = Objects.requireNonNull(notifyChanged);
        this.active = Objects.requireNonNull(active);
        this.status = Objects.requireNonNull(status);
    }

    Optional<Integer> add(DiagramElementId connectorId, double x, double y) {
        if (!active.getAsBoolean()) return Optional.empty();
        try {
            DiagramProject updated = layouts.addBendPoint(currentProject.get(), connectorId, x, y);
            update(updated);
            int index = layouts.bendPointIndexAt(updated, connectorId, x, y).orElse(-1);
            status.accept("Punto intermedio agregado.");
            return index < 0 ? Optional.empty() : Optional.of(index);
        } catch (IllegalArgumentException exception) {
            status.accept("No se pudo agregar punto intermedio: " + exception.getMessage());
            return Optional.empty();
        }
    }

    void move(DiagramElementId connectorId, int index, double x, double y) {
        if (!active.getAsBoolean()) return;
        try {
            update(layouts.moveBendPointTo(currentProject.get(), connectorId, index, x, y));
        } catch (IllegalArgumentException | IndexOutOfBoundsException exception) {
            status.accept("No se pudo mover punto intermedio: " + exception.getMessage());
        }
    }

    void remove(DiagramElementId connectorId, int index) {
        if (!active.getAsBoolean()) return;
        try {
            update(layouts.removeBendPoint(currentProject.get(), connectorId, index));
            status.accept("Punto intermedio eliminado.");
        } catch (IllegalArgumentException | IndexOutOfBoundsException exception) {
            status.accept("No se pudo eliminar punto intermedio: " + exception.getMessage());
        }
    }

    private void update(DiagramProject project) {
        updateProject.accept(project);
        notifyChanged.run();
    }
}
